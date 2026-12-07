# syntax=docker/dockerfile:1
# Build the SPA with Node, serve the static files with an unprivileged nginx.

# Debian-based node: the TypeScript and Vite native binaries target glibc
FROM node:22-slim AS build
WORKDIR /app
# Dependencies before sources: this npm ci layer is reused until package*.json changes
COPY package.json package-lock.json ./
RUN --mount=type=cache,target=/root/.npm npm ci
COPY . .
# The build script type-checks first (tsc -b && vite build)
RUN npm run build

# nginx as a non-root user, listening on 8080
FROM nginx/nginx-unprivileged:1.30-alpine AS runtime
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 8080
HEALTHCHECK --interval=10s CMD curl -fsS -o /dev/null http://127.0.0.1:8080/ || exit 1
