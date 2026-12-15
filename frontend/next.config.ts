import type { NextConfig } from "next";

const nextConfig: NextConfig = {
  cacheComponents: true,
  // La imagen de Docker (frontend/Dockerfile) compila con NEXT_OUTPUT=standalone: un servidor mínimo sin node_modules.
  output: process.env.NEXT_OUTPUT === "standalone" ? "standalone" : undefined,
  partialPrefetching: true,
};

export default nextConfig;
