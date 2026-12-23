FROM node:22-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY . .
RUN npm run build

FROM nginx:1.29-alpine
# Imazhi i nginx zëvendëson ${WEB_LISTEN}, ${API_UPSTREAM} dhe ${WEB_ROOT} në nisje.
ENV WEB_LISTEN=80 API_UPSTREAM=backend:8080 WEB_ROOT=/usr/share/nginx/html
# DNS-ja e brendshme e Docker-it, për emrin "backend".
RUN echo 'resolver 127.0.0.11 valid=5s ipv6=off;' > /etc/nginx/conf.d/resolver.conf
COPY nginx/default.conf.template /etc/nginx/templates/default.conf.template
COPY --from=build /app/dist /usr/share/nginx/html
HEALTHCHECK --interval=10s --timeout=3s CMD wget -qO /dev/null http://127.0.0.1:${WEB_LISTEN##*:}/ || exit 1
