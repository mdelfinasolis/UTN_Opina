"use client";

import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useEffect, useState, type ReactNode } from "react";
import LogoUtn from "@/components/LogoUtn";
import { useSesion } from "@/components/ProveedorSesion";
import { pedir } from "@/lib/api";

/** Opciones del panel (CU13, paso 7) y su ruta. */
const MENU: Record<string, string> = {
  Alumnos: "/admin/alumnos",
  Carreras: "/admin/carreras",
  Materias: "/admin/materias",
  Docentes: "/admin/docentes",
  "Asociaciones carrera-materia": "/admin/asociaciones",
  "Materias en curso": "/admin/materias-en-curso",
  "Asignaciones docentes": "/admin/asignaciones",
  "Importar datos": "/admin/importar",
};

/**
 * Diseño del panel de administración: menú lateral y "Cerrar sesión" (CU04). Exige una sesión de
 * administrador que ya cambió la contraseña inicial.
 */
export default function LayoutPanel({ children }: { children: ReactNode }) {
  const router = useRouter();
  const ruta = usePathname();
  const { sesion, cerrar } = useSesion();
  const [cerrando, setCerrando] = useState(false);
  const habilitado = sesion?.rol === "ADMINISTRADOR" && !sesion.primerIngreso;

  useEffect(() => {
    if (!habilitado) {
      router.replace(sesion?.rol === "ALUMNO" ? "/opiniones" : "/admin");
    }
  }, [habilitado, sesion, router]);

  if (!sesion || !habilitado) {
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
    router.replace("/admin");
  };

  const opciones = (sesion.opcionesMenu.length ? sesion.opcionesMenu : Object.keys(MENU)).filter((o) => MENU[o]);

  return (
    <div className="panel">
      <aside className="panel-lateral">
        <div style={{ display: "flex", alignItems: "center", gap: 10, padding: "4px 8px" }}>
          <LogoUtn tamanio={40} />
          <div style={{ display: "flex", flexDirection: "column" }}>
            <span style={{ font: "700 18px var(--font-titulo)" }}>UTN Opina</span>
            <span style={{ fontSize: 12, color: "#A9BBD6" }}>Administración</span>
          </div>
        </div>
        <nav aria-label="Panel de administración" style={{ display: "flex", flexDirection: "column", gap: 2 }}>
          {opciones.map((o) => (
            <Link key={o} href={MENU[o]} className="side" aria-current={ruta === MENU[o] || ruta.startsWith(`${MENU[o]}/`) ? "page" : undefined}>
              {o}
            </Link>
          ))}
        </nav>
        <div style={{ marginTop: "auto", borderTop: "1px solid #1F3A66", paddingTop: 14, display: "flex", flexDirection: "column", gap: 10 }}>
          <span style={{ fontSize: 13, color: "#A9BBD6", padding: "0 8px" }}>{sesion.nombreUsuario}</span>
          <button type="button" className="side" style={{ color: "#DCE5F2", border: "1px solid #2A4775" }} onClick={cerrarSesion} disabled={cerrando}>
            Cerrar sesión
          </button>
        </div>
      </aside>
      <main className="panel-principal">{children}</main>
    </div>
  );
}
