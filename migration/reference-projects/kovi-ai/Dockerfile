FROM node:24-alpine AS runtime-builder
WORKDIR /app
COPY package*.json ./
RUN npm ci
COPY . .
RUN npm run build:runtime

FROM node:24-alpine AS frontend-builder
WORKDIR /app/frontend
COPY frontend/package*.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

FROM node:24-alpine
WORKDIR /app
ENV NODE_ENV=production
COPY --from=runtime-builder /app/package*.json ./
RUN npm ci --omit=dev
RUN apk add --no-cache docker-cli git
COPY --from=runtime-builder /app/dist ./dist
COPY --from=frontend-builder /app/public/app ./public/app
COPY --from=runtime-builder /app/scripts/static-server.mjs ./scripts/static-server.mjs
RUN chown -R node:node /app
USER node
EXPOSE 3003
HEALTHCHECK --interval=15s --timeout=5s --start-period=15s --retries=5 CMD wget -qO- http://127.0.0.1:3003/health >/dev/null || exit 1
CMD ["node","dist/server.js"]
