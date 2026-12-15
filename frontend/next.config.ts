import type { NextConfig } from "next";

const nextConfig: NextConfig = {
  cacheComponents: true,
  // La imagen de Docker (frontend/Dockerfile) compila con NEXT_OUTPUT=standalone: un servidor mínimo sin node_modules.
  output: process.env.NEXT_OUTPUT === "standalone" ? "standalone" : undefined,
  partialPrefetching: true,
  experimental: {
    // Toda la app cuelga de la sesión en sessionStorage (ProveedorSesion la lee solo en el navegador), así
    // que ninguna ruta puede validar una navegación instantánea: no tiene sentido que Next.js lo señale.
    instantInsights: { validationLevel: "manual-warning" },
  },
};

export default nextConfig;
