# ---------- Stage 1: build ----------
FROM node:26-alpine AS build
WORKDIR /app

COPY package*.json ./
RUN npm ci --no-audit --no-fund

COPY . .
RUN npm run build -- --configuration production

# ---------- Stage 2: serve ----------
# Official NGINX image that runs as uid 101 and listens on 8080.
FROM nginxinc/nginx-unprivileged:1.30-alpine AS runtime

COPY --from=build /app/dist/ako-technologie/browser /usr/share/nginx/html
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY security-headers.conf /etc/nginx/snippets/security-headers.conf

USER 101
EXPOSE 8080

HEALTHCHECK --interval=10s --timeout=3s --start-period=5s --retries=5 \
  CMD wget -qO /dev/null http://127.0.0.1:8080/healthz || exit 1
