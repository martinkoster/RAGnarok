FROM node:20-alpine AS builder
WORKDIR /app

COPY admin-dashboard/package.json ./
RUN npm install

COPY admin-dashboard/ ./
RUN npm run build:prod

FROM nginx:alpine
COPY --from=builder /app/dist/admin-dashboard/browser /usr/share/nginx/html
COPY admin-dashboard/nginx.conf /etc/nginx/conf.d/default.conf
EXPOSE 4200
