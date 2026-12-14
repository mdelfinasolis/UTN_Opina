import type { Metadata, Viewport } from "next";
import { Inter, Space_Grotesk } from "next/font/google";
import { Suspense } from "react";
import ProveedorSesion from "@/components/ProveedorSesion";
import { Cargando } from "@/components/ui";
import "./globals.css";

/** Texto general (prototipo: Inter). */
const inter = Inter({
  variable: "--font-inter",
  subsets: ["latin"],
});

/** Títulos (prototipo: Space Grotesk). */
const spaceGrotesk = Space_Grotesk({
  variable: "--font-space-grotesk",
  subsets: ["latin"],
  weight: ["500", "600", "700"],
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
    <html lang="es" className={`${inter.variable} ${spaceGrotesk.variable}`}>
      <body>
        <Suspense fallback={<Cargando />}>
          <ProveedorSesion>{children}</ProveedorSesion>
        </Suspense>
      </body>
    </html>
  );
}
