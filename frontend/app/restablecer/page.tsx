"use client";

import { useRouter } from "next/navigation";
import { useState, type FormEvent } from "react";
import PantallaAcceso, { ResultadoAcceso, TituloAcceso } from "@/components/PantallaAcceso";
import { Campo, ErrorGeneral } from "@/components/ui";
import { ErrorApi, mensajeDe, pedir } from "@/lib/api";
import { MENSAJES } from "@/lib/mensajes";
import { dejarAviso } from "@/lib/sesionAlmacenada";
import { TEXTOS } from "@/lib/textos";
import { sinErrores, Validador, type Errores } from "@/lib/validaciones";

/** CU03 Restablecer contraseña, pasos 1 a 7: pedido del enlace de recuperación. */
export default function SolicitarRestablecimiento() {
  const router = useRouter();
  const [correo, setCorreo] = useState("");
  const [errores, setErrores] = useState<Errores>({});
  const [error, setError] = useState("");
  const [procesando, setProcesando] = useState(false);
  const [resultado, setResultado] = useState<{ texto: string; exito: boolean } | null>(null);

  const volverAlIngreso = (aviso?: string) => {
    if (aviso) {
      dejarAviso(aviso);
    }
    router.push("/");
  };

  const enviar = async (e: FormEvent) => {
    e.preventDefault();
    const v = new Validador().correo("correo", correo).resultado();
    setErrores(v);
    setError("");
    if (!sinErrores(v)) {
      return;
    }
    setProcesando(true);
    try {
      await pedir("/acceso/restablecimiento", { metodo: "POST", parametros: { correo: correo.trim() } });
      setResultado({ texto: MENSAJES.ENLACE_ENVIADO, exito: true });
    } catch (ex) {
      if (ex instanceof ErrorApi && ex.estado === 503) {
        setResultado({ texto: ex.message, exito: false });
      } else if (ex instanceof ErrorApi && ex.estado === 400) {
        setErrores(ex.errores);
      } else {
        setError(mensajeDe(ex));
      }
    } finally {
      setProcesando(false);
    }
  };

  return (
    <PantallaAcceso>
      {resultado ? (
        <ResultadoAcceso texto={resultado.texto} exito={resultado.exito} onAceptar={() => volverAlIngreso()} />
      ) : (
        <form onSubmit={enviar} noValidate style={{ display: "flex", flexDirection: "column", gap: 16 }}>
          <TituloAcceso
            titulo="Restablecer contraseña"
            bajada="Ingresá tu correo institucional y te enviaremos un enlace para definir una nueva contraseña. El enlace vence en 15 minutos."
          />
          <Campo
            etiqueta="Correo institucional"
            type="email"
            maxLength={100}
            placeholder="usuario@frsf.utn.edu.ar"
            autoComplete="email"
            value={correo}
            onChange={(e) => setCorreo(e.target.value)}
            error={errores.correo}
          />
          <ErrorGeneral texto={error} />
          <div className="dos-columnas">
            <button type="button" className="btn ghost" disabled={procesando} onClick={() => volverAlIngreso(TEXTOS.RESTABLECIMIENTO_CANCELADO)}>
              Cancelar
            </button>
            <button type="submit" className="btn" disabled={procesando}>
              {procesando ? "Enviando…" : "Enviar enlace"}
            </button>
          </div>
        </form>
      )}
    </PantallaAcceso>
  );
}
