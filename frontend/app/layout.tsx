import type { Metadata, Viewport } from "next";
import { Archivo, Public_Sans } from "next/font/google";
import { Suspense } from "react";
import ProveedorSesion from "@/components/ProveedorSesion";
import { Cargando } from "@/components/ui";
import "./globals.css";

/** Texto general: Public Sans (la tipografía del sistema de diseño del gobierno de EE.UU., sobria y neutra). */
const publicSans = Public_Sans({
  variable: "--font-texto-base",
  subsets: ["latin"],
});

/** Títulos: Archivo, en su corte más ancho y firme (no Space Grotesk, demasiado "landing" de IA). */
const archivo = Archivo({
  variable: "--font-titulo-base",
  subsets: ["latin"],
  weight: ["600", "700", "800"],
});

export const metadata: Metadata = {
  title: "UTN Opina",
  description:
    "Opiniones anónimas de los alumnos regulares sobre los docentes de la UTN Facultad Regional Santa Fe.",
};

export const viewport: Viewport = {
  width: "device-width",
  initialScale: 1,
  themeColor: "#0A1F44",
};

/**
 * Layout raíz: idioma español (RNF12), fuentes del prototipo y sesión. Todo lo que está debajo depende de la
 * sesión guardada en el navegador, así que se renderiza en el cliente; mientras tanto se muestra "Cargando…".
 */
export default function RootLayout({ children }: LayoutProps<"/">) {
  return (
    <html lang="es" className={`${publicSans.variable} ${archivo.variable}`}>
      <body>
        <Suspense fallback={<Cargando />}>
          <ProveedorSesion>{children}</ProveedorSesion>
        </Suspense>
      </body>
    </html>
  );
}
