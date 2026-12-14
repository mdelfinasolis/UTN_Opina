"use client";

import { useParams, useRouter } from "next/navigation";
import { useEffect, useState, type FormEvent } from "react";
import PantallaAcceso, { ResultadoAcceso, TituloAcceso } from "@/components/PantallaAcceso";
import { Campo, Cargando, ErrorGeneral } from "@/components/ui";
import { ErrorApi, mensajeDe, pedir } from "@/lib/api";
import { MENSAJES } from "@/lib/mensajes";
import { dejarAviso } from "@/lib/sesionAlmacenada";
import { TEXTOS } from "@/lib/textos";
import { sinErrores, Validador, type Errores } from "@/lib/validaciones";

/** CU03 Restablecer contraseña, pasos 8 a 14: el alumno abre el enlace y define la nueva contraseña. */
export default function RestablecerContrasena() {
  const router = useRouter();
  const { enlace } = useParams<{ enlace: string }>();
  const [estado, setEstado] = useState<"validando" | "formulario" | "resultado">("validando");
  const [resultado, setResultado] = useState<{ texto: string; exito: boolean }>({ texto: "", exito: false });
  const [nueva, setNueva] = useState("");
  const [confirmacion, setConfirmacion] = useState("");
  const [errores, setErrores] = useState<Errores>({});
  const [error, setError] = useState("");
  const [procesando, setProcesando] = useState(false);

  useEffect(() => {
    let vigente = true;
    pedir(`/acceso/restablecimiento/${encodeURIComponent(enlace)}`)
      .then(() => vigente && setEstado("formulario"))
      .catch((e) => {
        if (vigente) {
          setResultado({ texto: e instanceof ErrorApi ? e.message : MENSAJES.ENLACE_INVALIDO, exito: false });
          setEstado("resultado");
        }
      });
    return () => {
      vigente = false;
    };
  }, [enlace]);

  const confirmar = async (e: FormEvent) => {
    e.preventDefault();
    const v = new Validador().contrasenaNueva("nuevaContrasena", nueva, "confirmacion", confirmacion).resultado();
    setErrores(v);
    setError("");
    if (!sinErrores(v)) {
      return;
    }
    setProcesando(true);
    try {
      await pedir(`/acceso/restablecimiento/${encodeURIComponent(enlace)}`, {
        metodo: "POST",
        cuerpo: { nuevaContrasena: nueva, confirmacion },
      });
      setResultado({ texto: MENSAJES.CONTRASENA_RESTABLECIDA, exito: true });
      setEstado("resultado");
    } catch (ex) {
      if (ex instanceof ErrorApi && ex.estado === 400) {
        setErrores(ex.errores);
      } else if (ex instanceof ErrorApi && ex.estado === 404) {
        setResultado({ texto: ex.message, exito: false });
        setEstado("resultado");
      } else {
        setError(mensajeDe(ex));
      }
    } finally {
      setProcesando(false);
    }
  };

  const cancelar = () => {
    dejarAviso(TEXTOS.RESTABLECIMIENTO_CANCELADO);
    router.push("/");
  };

  return (
    <PantallaAcceso>
      {estado === "validando" && <Cargando texto="Verificando el enlace…" />}
      {estado === "resultado" && (
        <ResultadoAcceso texto={resultado.texto} exito={resultado.exito} onAceptar={() => router.push("/")} />
      )}
      {estado === "formulario" && (
        <form onSubmit={confirmar} noValidate style={{ display: "flex", flexDirection: "column", gap: 16 }}>
          <TituloAcceso
            titulo="Nueva contraseña"
            bajada="Entre 8 y 64 caracteres, con al menos una mayúscula, una minúscula y un número, sin espacios."
          />
          <Campo etiqueta="Nueva contraseña" type="password" maxLength={64} autoComplete="new-password" value={nueva} onChange={(e) => setNueva(e.target.value)} error={errores.nuevaContrasena} />
          <Campo etiqueta="Confirmación de nueva contraseña" type="password" maxLength={64} autoComplete="new-password" value={confirmacion} onChange={(e) => setConfirmacion(e.target.value)} error={errores.confirmacion} />
          <ErrorGeneral texto={error} />
          <div className="dos-columnas">
            <button type="button" className="btn ghost" onClick={cancelar} disabled={procesando}>
              Cancelar
            </button>
            <button type="submit" className="btn" disabled={procesando}>
              {procesando ? "Guardando…" : "Confirmar"}
            </button>
          </div>
        </form>
      )}
    </PantallaAcceso>
  );
}
