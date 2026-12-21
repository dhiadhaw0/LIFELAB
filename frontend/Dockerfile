# syntax=docker/dockerfile:1
FROM node:22-alpine AS deps
WORKDIR /app
COPY package.json package-lock.json .npmrc ./
RUN --mount=type=cache,target=/root/.npm npm ci

FROM node:22-alpine AS build
WORKDIR /app
COPY --from=deps /app/node_modules ./node_modules
COPY . .
# The browser only talks to this app; /api/v1/* is proxied to the backend. That destination is fixed at BUILD time
# (Next.js evaluates rewrites when it builds), so it is a build argument and not a runtime variable.
ARG BACKEND_URL=http://backend:8080
ENV BACKEND_URL=$BACKEND_URL NEXT_TELEMETRY_DISABLED=1
RUN npm run build

FROM node:22-alpine AS run
ENV NODE_ENV=production NEXT_TELEMETRY_DISABLED=1 PORT=3000 HOSTNAME=0.0.0.0
WORKDIR /app
RUN addgroup -S lifelab && adduser -S lifelab -G lifelab
COPY --from=build --chown=lifelab:lifelab /app/.next/standalone ./
COPY --from=build --chown=lifelab:lifelab /app/.next/static ./.next/static
USER lifelab
EXPOSE 3000
# 127.0.0.1, not localhost: Alpine resolves localhost to ::1 first and the server listens on IPv4 only.
HEALTHCHECK --interval=15s --timeout=3s --start-period=20s --retries=5 \
  CMD wget -qO- http://127.0.0.1:3000/login >/dev/null || exit 1
CMD ["node", "server.js"]
