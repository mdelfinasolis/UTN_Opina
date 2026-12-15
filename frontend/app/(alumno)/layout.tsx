"use client";

import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useEffect, useState, type ReactNode } from "react";
import LogoUtn from "@/components/LogoUtn";
import { useSesion } from "@/components/ProveedorSesion";
import { Avatar } from "@/components/ui";
import { pedir } from "@/lib/api";
import { iniciales } from "@/lib/formato";

/** Opciones del menú principal del alumno (CU02, paso 7) y su ruta. */
const MENU: Record<string, string> = {
  Opiniones: "/opiniones",
  "Cargar opinión": "/cargar",
  "Mis opiniones": "/mis-opiniones",
  Usuario: "/usuario",
};

/**
 * Diseño de las pantallas del alumno: encabezado con el menú principal y "Cerrar sesión" (CU04).
 * Sin sesión de alumno, vuelve al acceso.
 */
export default function LayoutAlumno({ children }: { children: ReactNode }) {
  const router = useRouter();
  const ruta = usePathname();
  const { sesion, cerrar } = useSesion();
  const [cerrando, setCerrando] = useState(false);
  const esAlumno = sesion?.rol === "ALUMNO";

  useEffect(() => {
    if (!esAlumno) {
      router.replace(sesion ? "/admin" : "/");
    }
  }, [esAlumno, sesion, router]);

  if (!sesion || !esAlumno) {
    return null;
  }

  const cerrarSesion = async () => {
    setCerrando(true);
    try {
      await pedir("/acceso/cierre", { metodo: "POST" });
    } catch {
      // Aunque la API no responda, la sesión se olvida en el navegador.
    }
    cerrar();
    router.replace("/");
  };

  const opciones = (sesion.opcionesMenu.length ? sesion.opcionesMenu : Object.keys(MENU)).filter((o) => MENU[o]);

  return (
    <>
      <header className="app-encabezado">
        <div className="app-encabezado-interior">
          <Link href="/opiniones" style={{ display: "flex", alignItems: "center", gap: 12, textDecoration: "none" }}>
            <LogoUtn tamanio={40} variante="claro" />
            <span style={{ font: "700 20px var(--font-titulo)", color: "var(--marino)" }}>UTN Opina</span>
          </Link>
          <nav aria-label="Menú principal" className="nav-alumno">
            {opciones.map((o) => (
              <Link key={o} href={MENU[o]} aria-current={ruta.startsWith(MENU[o]) ? "page" : undefined}>
                {o}
              </Link>
            ))}
          </nav>
          <div style={{ display: "flex", alignItems: "center", gap: 12 }}>
            <span title={sesion.nombreUsuario}>
              <Avatar texto={iniciales(sesion.nombreUsuario)} tamanio={38} oscuro />
              <span className="solo-lectores">{sesion.nombreUsuario}</span>
            </span>
            <button type="button" className="btn ghost" style={{ minHeight: 40, fontSize: 14 }} onClick={cerrarSesion} disabled={cerrando}>
              Cerrar sesión
            </button>
          </div>
        </div>
      </header>
      <main className="app-principal">{children}</main>
    </>
  );
}
