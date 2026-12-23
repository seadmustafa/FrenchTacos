#!/usr/bin/env bash
# Instalon ose përditëson French Tacos direkt në një server Linux me systemd, pa Docker.
#
#   sudo ./deploy/install.sh https://adresa-publike [emaili-i-pronarit]
#
# Duhen: Java 21, PostgreSQL, nginx, dhe për ndërtimin Maven e Node 22.22+.
# Me SKIP_BUILD=1 përdoren backend/target/loyalty-api.jar dhe frontend/dist të gatshme.
# Skripti nuk instalon paketa dhe nuk prek faqet e tjera të nginx.
set -euo pipefail
cd "$(dirname "$0")/.."

ENV_FILE=/etc/french-tacos.env
APP_DIR=/opt/french-tacos

fail() { echo "GABIM: $*" >&2; exit 1; }
get() { sed -n "s/^$1=//p" "$ENV_FILE" | tail -1; }
# Ruan vlerën vetëm kur mungon, që një ekzekutim i dytë të mos prishë konfigurimin.
default() { [ -n "$(get "$1")" ] || { sed -i "/^$1=/d" "$ENV_FILE"; echo "$1=$2" >> "$ENV_FILE"; }; }
busy() { ss -Hltn "sport = :$1" | grep -q .; }
free_port() { local p=$1; while busy "$p" || [ "$p" = "${2:-}" ]; do p=$((p + 1)); done; echo "$p"; }

[ "$(id -u)" = 0 ] || fail "ekzekutoje me sudo"
tools=(java psql nginx openssl ss curl systemctl runuser)
[ -n "${SKIP_BUILD:-}" ] || tools+=(mvn npm)
for tool in "${tools[@]}"; do command -v "$tool" >/dev/null || fail "mungon $tool"; done
JAVA=$(readlink -f "${JAVA_BIN:-$(command -v java)}")
"$JAVA" -version 2>&1 | grep -qE 'version "(2[1-9]|[3-9][0-9])' || fail "duhet Java 21 ose më e re (vendos JAVA_BIN nëse ke disa)"

[ -f "$ENV_FILE" ] || (umask 077; touch "$ENV_FILE")
default PUBLIC_URL "${1:-}"
PUBLIC_URL=$(get PUBLIC_URL)
case "$PUBLIC_URL" in
  https://*) default SECURE_COOKIES true ;;
  http://*) default SECURE_COOKIES false ;;
  *) fail "jep adresën publike, p.sh. https://karta.example.com" ;;
esac
default SERVER_ADDRESS 127.0.0.1
default API_DOCS_ENABLED false
default DB_HOST localhost
default DB_PORT 5432
default DB_NAME frenchtacos
default DB_USER frenchtacos
default DB_PASSWORD "$(openssl rand -hex 24)"
default OWNER_NAME Pronari
default OWNER_EMAIL "${2:-}"
[ -n "$(get OWNER_EMAIL)" ] || fail "jep emailin e pronarit si vlerë të dytë"
default OWNER_PASSWORD "$(openssl rand -hex 10)"
default PORT "$(free_port 8081)"
default WEB_PORT "$(free_port 3000 "$(get PORT)")"
PORT=$(get PORT)
WEB_PORT=$(get WEB_PORT)

echo "1/4 Databaza $(get DB_NAME)"
runuser -u postgres -- psql -p "$(get DB_PORT)" -d postgres -X -q -v ON_ERROR_STOP=1 \
  -v db="$(get DB_NAME)" -v usr="$(get DB_USER)" -v pw="$(get DB_PASSWORD)" <<'SQL'
select format('create role %I login', :'usr') where not exists (select from pg_roles where rolname = :'usr') \gexec
alter role :"usr" password :'pw';
select format('create database %I owner %I encoding ''UTF8'' template template0', :'db', :'usr') where not exists (select from pg_database where datname = :'db') \gexec
SQL
PGPASSWORD=$(get DB_PASSWORD) psql -h localhost -p "$(get DB_PORT)" -U "$(get DB_USER)" -d "$(get DB_NAME)" -XqAtc 'select 1' >/dev/null

echo "2/4 Ndërtimi"
if [ -z "${SKIP_BUILD:-}" ]; then
  (cd backend && mvn -q -B package -DskipTests)
  (cd frontend && npm ci --no-audit --no-fund && npm run build)
fi
[ -f backend/target/loyalty-api.jar ] && [ -f frontend/dist/index.html ] || fail "mungojnë skedarët e ndërtuar"

echo "3/4 Shërbimi dhe nginx"
id frenchtacos >/dev/null 2>&1 || useradd --system --no-create-home --shell /usr/sbin/nologin frenchtacos
install -d -m 755 "$APP_DIR"
install -m 644 backend/target/loyalty-api.jar "$APP_DIR/loyalty-api.jar"
rm -rf "$APP_DIR/web.new"
cp -r frontend/dist "$APP_DIR/web.new"
chmod -R a+rX "$APP_DIR/web.new"
rm -rf "$APP_DIR/web"
mv "$APP_DIR/web.new" "$APP_DIR/web"

sed "s#@JAVA@#$JAVA#" deploy/french-tacos.service > /etc/systemd/system/french-tacos.service
systemctl daemon-reload
systemctl enable -q french-tacos
systemctl restart french-tacos

# Me HTTPS, proxy-ja TLS është në të njëjtin server; pa të, porta hapet drejtpërdrejt.
case "$PUBLIC_URL" in https://*) listen="127.0.0.1:$WEB_PORT" ;; *) listen="$WEB_PORT" ;; esac
site=/etc/nginx/conf.d/french-tacos.conf
sed -e "s#\${WEB_LISTEN}#$listen#" -e "s#\${API_UPSTREAM}#127.0.0.1:$PORT#" -e "s#\${WEB_ROOT}#$APP_DIR/web#" \
  frontend/nginx/default.conf.template > "$site"
nginx -t -q || { rm -f "$site"; fail "nginx nuk e pranoi konfigurimin; faqet e tjera mbetën si ishin"; }
systemctl enable -q nginx
systemctl reload-or-restart nginx

echo "4/4 Kontrolli"
for _ in $(seq 60); do
  curl -fs -o /dev/null "http://127.0.0.1:$PORT/actuator/health" && break
  sleep 2
done
curl -fsS -o /dev/null "http://127.0.0.1:$PORT/actuator/health" || fail "API-ja nuk u nis; shiko: journalctl -u french-tacos -n 100"
curl -fsS -o /dev/null "http://127.0.0.1:$WEB_PORT/"
curl -fsS -o /dev/null "http://127.0.0.1:$WEB_PORT/api/auth/csrf"

cat <<EOF

Gati.
  Faqja:     porta $WEB_PORT ($PUBLIC_URL)
  API:       127.0.0.1:$PORT
  Databaza:  $(get DB_NAME)
  Paneli:    $PUBLIC_URL/paneli, emaili $(get OWNER_EMAIL), fjalëkalimi te $ENV_FILE (OWNER_PASSWORD)
EOF
[ -n "$(get MAIL_HOST)" ] || echo "  KUJDES: shto MAIL_* te $ENV_FILE dhe rinise shërbimin; pa SMTP klientët nuk marrin kodin."
case "$PUBLIC_URL" in http://*) echo "  KUJDES: pa HTTPS telefoni nuk e hap kamerën e arkës." ;; esac
