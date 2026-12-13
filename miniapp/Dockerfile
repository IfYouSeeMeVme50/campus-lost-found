FROM node:22-alpine AS build
# 可选 npm 镜像源（留空则使用官方 registry，由 deploy/docker-compose.yml 传入）
ARG NPM_REGISTRY=""
WORKDIR /app
COPY package.json package-lock.json ./
RUN if [ -n "$NPM_REGISTRY" ]; then npm config set registry "$NPM_REGISTRY"; fi && \
    npm ci --no-audit --no-fund
COPY . .
RUN npm run build:h5

FROM nginx:1.27-alpine
COPY --from=build /app/dist/build/h5 /usr/share/nginx/html
COPY nginx.conf /etc/nginx/conf.d/default.conf
EXPOSE 80
