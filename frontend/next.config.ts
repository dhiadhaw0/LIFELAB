import type { NextConfig } from "next";

/**
 * The browser only ever talks to this origin. `/api/v1/*` is proxied to Spring Boot, which keeps
 * the HttpOnly auth cookies first-party (no third-party-cookie or CORS problems) in dev and prod.
 * BACKEND_URL is server-side only; it is never exposed to the browser.
 */
const backendUrl = process.env.BACKEND_URL ?? "http://localhost:8080";

const nextConfig: NextConfig = {
  output: "standalone",
  poweredByHeader: false,
  async headers() {
    // Baseline hardening for every page. A strict Content-Security-Policy is scheduled for Phase 5.
    return [
      {
        source: "/:path*",
        headers: [
          { key: "X-Content-Type-Options", value: "nosniff" },
          { key: "X-Frame-Options", value: "DENY" },
          { key: "Referrer-Policy", value: "strict-origin-when-cross-origin" },
          { key: "Permissions-Policy", value: "camera=(), microphone=(), geolocation=()" },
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
