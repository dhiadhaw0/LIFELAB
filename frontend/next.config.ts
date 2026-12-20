import type { NextConfig } from "next";

/**
 * The browser only ever talks to this origin. `/api/v1/*` is proxied to Spring Boot, which keeps
 * the HttpOnly auth cookies first-party (no third-party-cookie or CORS problems) in dev and prod.
 * BACKEND_URL is server-side only; it is never exposed to the browser.
 */
const backendUrl = process.env.BACKEND_URL ?? "http://localhost:8080";

const isProd = process.env.NODE_ENV === "production";

/**
 * Content-Security-Policy. The browser only talks to this origin (the API is proxied), loads nothing from elsewhere, and
 * the page cannot be framed. Scripts and styles still allow 'unsafe-inline' because Next.js writes its bootstrap and
 * streaming scripts inline; a nonce-based policy needs a per-request proxy and fully dynamic rendering, which is a
 * documented follow-up (docs/security.md). Development also needs eval and a websocket for hot reloading.
 */
const csp = [
  "default-src 'self'",
  `script-src 'self' 'unsafe-inline'${isProd ? "" : " 'unsafe-eval'"}`,
  "style-src 'self' 'unsafe-inline'",
  "img-src 'self' data: blob:",
  "font-src 'self' data:",
  `connect-src 'self'${isProd ? "" : " ws: wss:"}`,
  "object-src 'none'",
  "base-uri 'self'",
  "form-action 'self'",
  "frame-ancestors 'none'",
].join("; ");

const nextConfig: NextConfig = {
  output: "standalone",
  poweredByHeader: false,
  async headers() {
    // Hardening for every page. HSTS is only meaningful (and only honoured) over HTTPS, so it is sent in production builds.
    return [
      {
        source: "/:path*",
        headers: [
          { key: "X-Content-Type-Options", value: "nosniff" },
          { key: "X-Frame-Options", value: "DENY" },
          { key: "Referrer-Policy", value: "strict-origin-when-cross-origin" },
          { key: "Permissions-Policy", value: "camera=(), microphone=(), geolocation=()" },
          { key: "Content-Security-Policy", value: csp },
          { key: "Cross-Origin-Opener-Policy", value: "same-origin" },
          ...(isProd ? [{ key: "Strict-Transport-Security", value: "max-age=31536000" }] : []),
        ],
      },
    ];
  },
  async rewrites() {
    return [{ source: "/api/v1/:path*", destination: `${backendUrl}/api/v1/:path*` }];
  },
  turbopack: {
    rules: {
      "*.css": {
        loaders: ["@tailwindcss/turbopack"],
        as: "*.css",
      },
    },
  },
};

export default nextConfig;
