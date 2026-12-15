"use client";

import { useEffect, useState, type FormEvent } from "react";
import { Aviso, Campo, Cargando, ErrorGeneral, Vacio } from "@/components/ui";
import { ErrorApi, mensajeDe, pedir } from "@/lib/api";
import { iniciales } from "@/lib/formato";
import { MENSAJES } from "@/lib/mensajes";
import { TEXTOS } from "@/lib/textos";
import type { PerfilAlumnoDTO } from "@/lib/tipos";
import { sinErrores, Validador, type Errores } from "@/lib/validaciones";

/** Dato de solo lectura del perfil. */
function Dato({ titulo, valor }: { titulo: string; valor: string }) {
  return (
    <div>
      <dt style={{ font: "600 12px var(--font-texto)", color: "var(--texto-tenue)", textTransform: "uppercase", letterSpacing: "0.05em" }}>
        {titulo}
      </dt>
      <dd style={{ margin: "4px 0 0", fontSize: 16, lineHeight: 1.45, overflowWrap: "anywhere" }}>{valor}</dd>
    </div>
  );
}

/** CU05 Consultar perfil y CU06 Modificar contraseña (punto de extensión "GestionarPerfil"). */
export default function Usuario() {
  const [perfil, setPerfil] = useState<PerfilAlumnoDTO | null>(null);
  const [errorPerfil, setErrorPerfil] = useState("");
  const [aviso, setAviso] = useState("");
  const [abierto, setAbierto] = useState(false);
  const [actual, setActual] = useState("");
  const [nueva, setNueva] = useState("");
  const [confirmacion, setConfirmacion] = useState("");
  const [errores, setErrores] = useState<Errores>({});
  const [error, setError] = useState("");
  const [procesando, setProcesando] = useState(false);

  useEffect(() => {
    pedir<PerfilAlumnoDTO>("/perfil")
      .then(setPerfil)
      .catch(() => setErrorPerfil(MENSAJES.PERFIL_NO_DISPONIBLE));
  }, []);

  const limpiar = () => {
    setActual("");
    setNueva("");
    setConfirmacion("");
    setErrores({});
    setError("");
  };

  const cancelar = () => {
    limpiar();
    setAbierto(false);
    setAviso(TEXTOS.MODIFICACION_CONTRASENA_CANCELADA);
  };

  const guardar = async (e: FormEvent) => {
    e.preventDefault();
    const v = new Validador()
      .obligatorio("contrasenaActual", actual)
      .contrasenaNueva("nuevaContrasena", nueva, "confirmacion", confirmacion)
      .resultado();
    if (actual.length > 64) {
      v.contrasenaActual = MENSAJES.FORMATO_CONTRASENA_INGRESO;
    }
    setErrores(v);
    setError("");
    if (!sinErrores(v)) {
      return;
    }
    setProcesando(true);
    try {
      await pedir("/perfil/contrasena", {
        metodo: "PUT",
        cuerpo: { contrasenaActual: actual, nuevaContrasena: nueva, confirmacion },
      });
      limpiar();
      setAbierto(false);
      setAviso(MENSAJES.CONTRASENA_MODIFICADA);
    } catch (ex) {
      if (ex instanceof ErrorApi) {
        setErrores(ex.errores);
        if (ex.estado !== 400 && !ex.errores.contrasenaActual) {
          setError(ex.message);
        }
      } else {
        setError(mensajeDe(ex));
      }
    } finally {
      setProcesando(false);
    }
  };

  if (errorPerfil) {
    return <Vacio>{errorPerfil}</Vacio>;
  }
  if (!perfil) {
    return <Cargando />;
  }

  return (
    <section style={{ display: "flex", flexDirection: "column", gap: 20, maxWidth: 860, width: "100%", margin: "0 auto" }}>
      <Aviso texto={aviso} onCerrar={() => setAviso("")} />
      <div className="tarjeta" style={{ borderRadius: 20, overflow: "hidden" }}>
        <div style={{ background: "var(--marino)", padding: 28, display: "flex", flexWrap: "wrap", alignItems: "center", gap: 18 }}>
          <span
            aria-hidden="true"
            style={{ width: 72, height: 72, borderRadius: "50%", background: "#fff", color: "var(--marino)", font: "700 26px var(--font-titulo)", display: "flex", alignItems: "center", justifyContent: "center" }}
          >
            {iniciales(`${perfil.nombre} ${perfil.apellido}`)}
          </span>
          <div style={{ display: "flex", flexDirection: "column", gap: 4, color: "#fff" }}>
            <h1 style={{ font: "700 28px var(--font-titulo)", color: "#fff" }}>
              {perfil.nombre} {perfil.apellido}
            </h1>
            <span style={{ fontSize: 14, color: "#B6C6DE" }}>Legajo {perfil.legajo}</span>
          </div>
        </div>
        <dl style={{ margin: 0, padding: "24px 28px", display: "grid", gridTemplateColumns: "repeat(auto-fill, minmax(240px, 1fr))", gap: "18px 24px" }}>
          <Dato titulo="Nombre" valor={perfil.nombre} />
          <Dato titulo="Apellido" valor={perfil.apellido} />
          <Dato titulo="DNI" valor={perfil.dni} />
          <Dato titulo="Legajo" valor={String(perfil.legajo)} />
          <Dato titulo="Correo institucional" valor={perfil.correoInstitucional} />
          <Dato titulo={perfil.carreras.length === 1 ? "Carrera" : "Carreras"} valor={perfil.carreras.join(" · ")} />
        </dl>
        <div style={{ padding: "0 28px 24px", display: "flex", flexWrap: "wrap", justifyContent: "space-between", alignItems: "center", gap: 12 }}>
          <span style={{ fontSize: 13, color: "var(--texto-tenue)" }}>
            Tus datos los gestiona la facultad y no pueden modificarse desde acá.
          </span>
          {!abierto && (
            <button
              type="button"
              className="btn ghost"
              onClick={() => {
                setAviso("");
                setAbierto(true);
              }}
            >
              Modificar contraseña
            </button>
          )}
        </div>
      </div>

      {abierto && (
        <form onSubmit={guardar} noValidate className="tarjeta" style={{ borderRadius: 20, padding: 28, display: "flex", flexDirection: "column", gap: 16 }}>
          <h2 style={{ font: "700 22px var(--font-titulo)" }}>Modificar contraseña</h2>
          <div className="grilla-campos" style={{ gridTemplateColumns: "repeat(auto-fill, minmax(220px, 1fr))" }}>
            <Campo etiqueta="Contraseña actual" type="password" maxLength={64} autoComplete="current-password" value={actual} onChange={(e) => setActual(e.target.value)} error={errores.contrasenaActual} />
            <Campo etiqueta="Nueva contraseña" type="password" maxLength={64} placeholder="Entre 8 y 64 caracteres" autoComplete="new-password" value={nueva} onChange={(e) => setNueva(e.target.value)} error={errores.nuevaContrasena} />
            <Campo etiqueta="Confirmación de nueva contraseña" type="password" maxLength={64} autoComplete="new-password" value={confirmacion} onChange={(e) => setConfirmacion(e.target.value)} error={errores.confirmacion} />
          </div>
          <span className="ayuda">Al menos una mayúscula, una minúscula y un número, sin espacios.</span>
          <ErrorGeneral texto={error} />
          <div className="botonera">
            <button type="button" className="btn ghost" onClick={cancelar} disabled={procesando}>
              Cancelar
            </button>
            <button type="submit" className="btn" disabled={procesando}>
              {procesando ? "Guardando…" : "Guardar"}
            </button>
          </div>
        </form>
      )}
    </section>
  );
}
