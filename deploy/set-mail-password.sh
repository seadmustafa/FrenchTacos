#!/usr/bin/env bash
# Kërkon fjalëkalimin e SMTP pa e shfaqur, e provon te serveri i emailit, e ruan dhe rinis shërbimin.
# Duhen më parë MAIL_HOST, MAIL_PORT dhe MAIL_USERNAME te /etc/french-tacos.env.
set -euo pipefail

ENV_FILE=/etc/french-tacos.env
fail() { echo "GABIM: $*" >&2; exit 1; }
get() { sed -n "s/^$1=//p" "$ENV_FILE" | tail -1; }

[ "$(id -u)" = 0 ] || fail "ekzekutoje me sudo"
host=$(get MAIL_HOST) port=$(get MAIL_PORT) user=$(get MAIL_USERNAME)
[ -n "$host" ] && [ -n "$port" ] && [ -n "$user" ] || fail "mungon MAIL_HOST, MAIL_PORT ose MAIL_USERNAME te $ENV_FILE"

read -rsp "Fjalëkalimi SMTP për $user (nuk shfaqet): " password; echo
[[ "$password" =~ ^[A-Za-z0-9-]+$ ]] || fail "prisja vetëm shkronja, numra dhe viza; nuk u ruajt asgjë"

# Të dhënat kalojnë nga stdin, që fjalëkalimi të mos duket te lista e proceseve.
status=0
printf 'user = "%s:%s"\n' "$user" "$password" |
  curl -sS -K - --ssl-reqd --max-time 25 -o /dev/null "smtp://$host:$port" 2>/dev/null || status=$?
case $status in
  0|8) ;; # hyrja kaloi; disa serverë refuzojnë vetëm komandën HELP që curl dërgon pas saj
  67) fail "serveri i emailit nuk e pranoi fjalëkalimin; nuk u ruajt asgjë" ;;
  *) fail "nuk u lidha me $host:$port (curl $status); nuk u ruajt asgjë" ;;
esac

tmp=$(mktemp "$ENV_FILE.XXXXXX") # mktemp e krijon me leje 0600
trap 'rm -f "$tmp"' EXIT
sed '/^MAIL_PASSWORD=/d' "$ENV_FILE" > "$tmp"
printf 'MAIL_PASSWORD=%s\n' "$password" >> "$tmp"
mv "$tmp" "$ENV_FILE"
systemctl restart french-tacos
echo "Gati. Fjalëkalimi u pranua dhe u ruajt, dhe French Tacos u rinis."
