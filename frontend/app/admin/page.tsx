"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useEffect, useState, type FormEvent } from "react";
import LogoUtn from "@/components/LogoUtn";
import { useSesion } from "@/components/ProveedorSesion";
import { Aviso, Campo, ErrorGeneral } from "@/components/ui";
import { ErrorApi, mensajeDe, pedir } from "@/lib/api";
import { MENSAJES } from "@/lib/mensajes";
import type { SesionDTO } from "@/lib/tipos";
import { useAviso } from "@/lib/useAviso";
import { sinErrores, Validador, type Errores } from "@/lib/validaciones";

/**
 * CU13 Iniciar sesión como administrador. En el primer ingreso exige cambiar la contraseña inicial
 * (alt. 6) antes de mostrar el panel.
 */
export default function AccesoAdministrador() {
  const router = useRouter();
  const { sesion, abrir, actualizar, cerrar } = useSesion();
  const [aviso, setAviso] = useAviso();
  const [usuario, setUsuario] = useState("");
  const [contrasena, setContrasena] = useState("");
  const [nueva, setNueva] = useState("");
  const [confirmacion, setConfirmacion] = useState("");
  const [errores, setErrores] = useState<Errores>({});
  const [error, setError] = useState("");
  const [procesando, setProcesando] = useState(false);
  const cambioInicial = sesion?.rol === "ADMINISTRADOR" && sesion.primerIngreso;

  useEffect(() => {
    if (sesion?.rol === "ALUMNO") {
      router.replace("/opiniones");
    } else if (sesion?.rol === "ADMINISTRADOR" && !sesion.primerIngreso) {
      router.replace("/admin/alumnos");
    }
  }, [sesion, router]);

  const ingresar = async (e: FormEvent) => {
    e.preventDefault();
    const v = new Validador().obligatorio("usuario", usuario).obligatorio("contrasena", contrasena).resultado();
    if (usuario.length > 50) v.usuario = MENSAJES.FORMATO_USUARIO;
    if (contrasena.length > 64) v.contrasena = MENSAJES.FORMATO_CONTRASENA_INGRESO;
    setErrores(v);
    setError("");
    if (!sinErrores(v)) {
      return;
    }
    setProcesando(true);
    try {
      abrir(await pedir<SesionDTO>("/admin/acceso/ingreso", { metodo: "POST", cuerpo: { usuario: usuario.trim(), contrasena } }));
      setContrasena("");
    } catch (ex) {
      if (ex instanceof ErrorApi && ex.estado === 400) {
        setErrores(ex.errores);
      } else {
        setError(mensajeDe(ex));
        setContrasena("");
      }
    } finally {
      setProcesando(false);
    }
  };

  const cambiarInicial = async (e: FormEvent) => {
    e.preventDefault();
    const v = new Validador().contrasenaNueva("nuevaContrasena", nueva, "confirmacion", confirmacion).resultado();
    setErrores(v);
    setError("");
    if (!sinErrores(v)) {
      return;
    }
    setProcesando(true);
    try {
      await pedir("/admin/acceso/contrasena-inicial", { metodo: "PUT", cuerpo: { contrasenaActual: null, nuevaContrasena: nueva, confirmacion } });
      actualizar({ primerIngreso: false });
    } catch (ex) {
      if (ex instanceof ErrorApi && ex.estado === 400) {
        setErrores(ex.errores);
      } else {
        setError(mensajeDe(ex));
      }
    } finally {
      setProcesando(false);
    }
  };

  const salir = async () => {
    try {
      await pedir("/acceso/cierre", { metodo: "POST" });
    } catch {
      // la sesión se olvida igual
    }
    cerrar();
    setNueva("");
    setConfirmacion("");
    setErrores({});
  };

  if (sesion && !cambioInicial) {
    return null;
  }

  return (
    <div style={{ minHeight: "100vh", background: "var(--marino)", display: "flex", alignItems: "center", justifyContent: "center", padding: "48px 24px" }}>
      <main style={{ width: "100%", maxWidth: 420, background: "#fff", borderRadius: 20, padding: 32, display: "flex", flexDirection: "column", gap: 18 }}>
        <div style={{ display: "flex", alignItems: "center", gap: 12 }}>
          <LogoUtn tamanio={48} variante="claro" />
          <div style={{ display: "flex", flexDirection: "column" }}>
            <span style={{ font: "700 20px var(--font-titulo)", color: "var(--marino)" }}>UTN Opina</span>
            <span style={{ fontSize: 13, color: "var(--texto-tenue)" }}>Panel de administración</span>
          </div>
        </div>
        <h1 style={{ font: "700 26px var(--font-titulo)" }}>Acceso administrador</h1>
        <Aviso texto={aviso} onCerrar={() => setAviso("")} />

        {cambioInicial ? (
          <form onSubmit={cambiarInicial} noValidate style={{ display: "flex", flexDirection: "column", gap: 16 }}>
            <div className="info" role="status">
              {MENSAJES.CAMBIO_INICIAL_OBLIGATORIO}.
            </div>
            <Campo etiqueta="Nueva contraseña" type="password" maxLength={64} placeholder="Entre 8 y 64 caracteres" autoComplete="new-password" value={nueva} onChange={(e) => setNueva(e.target.value)} error={errores.nuevaContrasena} />
            <Campo etiqueta="Confirmación de nueva contraseña" type="password" maxLength={64} autoComplete="new-password" value={confirmacion} onChange={(e) => setConfirmacion(e.target.value)} error={errores.confirmacion} />
            <span className="ayuda">Al menos una mayúscula, una minúscula y un número, sin espacios.</span>
            <ErrorGeneral texto={error} />
            <button type="submit" className="btn" disabled={procesando}>
              {procesando ? "Guardando…" : "Confirmar"}
            </button>
            <button type="button" className="link" onClick={salir} disabled={procesando}>
              Cerrar sesión
            </button>
          </form>
        ) : (
          <form onSubmit={ingresar} noValidate style={{ display: "flex", flexDirection: "column", gap: 16 }}>
            <Campo etiqueta="Usuario" maxLength={50} placeholder="admin.opina" autoComplete="username" value={usuario} onChange={(e) => setUsuario(e.target.value)} error={errores.usuario} />
            <Campo etiqueta="Contraseña" type="password" maxLength={64} autoComplete="current-password" value={contrasena} onChange={(e) => setContrasena(e.target.value)} error={errores.contrasena} />
            <ErrorGeneral texto={error} />
            <button type="submit" className="btn" disabled={procesando}>
              {procesando ? "Ingresando…" : "Ingresar"}
            </button>
            <Link href="/" style={{ font: "600 14px var(--font-texto)", textAlign: "center", padding: 10 }}>
              Volver al acceso de alumnos
            </Link>
          </form>
        )}
      </main>
    </div>
  );
}
