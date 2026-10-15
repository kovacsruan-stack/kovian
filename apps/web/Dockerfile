FROM node:22-alpine AS build
WORKDIR /workspace
COPY package.json package-lock.json ./
RUN npm ci
COPY index.html vite.config.ts tsconfig.json .
COPY src ./src
ARG VITE_KOVIAN_API_BASE_URL
ARG VITE_KOVIAN_OIDC_AUTHORITY
ARG VITE_KOVIAN_OIDC_CLIENT_ID
ARG VITE_KOVIAN_OIDC_REDIRECT_URI
ARG VITE_KOVIAN_OIDC_POST_LOGOUT_REDIRECT_URI
ENV VITE_KOVIAN_API_BASE_URL=$VITE_KOVIAN_API_BASE_URL \
    VITE_KOVIAN_OIDC_AUTHORITY=$VITE_KOVIAN_OIDC_AUTHORITY \
    VITE_KOVIAN_OIDC_CLIENT_ID=$VITE_KOVIAN_OIDC_CLIENT_ID \
    VITE_KOVIAN_OIDC_REDIRECT_URI=$VITE_KOVIAN_OIDC_REDIRECT_URI \
    VITE_KOVIAN_OIDC_POST_LOGOUT_REDIRECT_URI=$VITE_KOVIAN_OIDC_POST_LOGOUT_REDIRECT_URI
RUN npm run build

FROM nginxinc/nginx-unprivileged:1.28-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /workspace/dist /usr/share/nginx/html
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=3s --start-period=10s --retries=3 CMD wget -q -O /dev/null http://127.0.0.1:8080/healthz || exit 1
