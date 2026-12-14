"use client";

import { useState, type FormEvent } from "react";
import { ErrorGeneral, SelectorAranias } from "./ui";
import { aRespuestasDTO, PREGUNTAS, sinResponder, type Respuestas } from "@/lib/cuestionario";
import { ErrorApi, mensajeDe } from "@/lib/api";
import { MENSAJES } from "@/lib/mensajes";
import type { RespuestaDTO } from "@/lib/tipos";

/** Botones Sí / No de una pregunta. */
function SiNo({ valor, onCambio, etiqueta }: { valor: boolean | undefined; onCambio: (v: boolean) => void; etiqueta: string }) {
  return (
    <div role="radiogroup" aria-label={etiqueta} style={{ display: "flex", gap: 10 }}>
      {([
        ["Sí", true],
        ["No", false],
      ] as const).map(([texto, v]) => {
        const elegido = valor === v;
        return (
          <button
            key={texto}
            type="button"
            role="radio"
            aria-checked={elegido}
            onClick={() => onCambio(v)}
            style={{
              font: "600 15px var(--font-texto)",
              minHeight: 44,
              minWidth: 96,
              borderRadius: 10,
              cursor: "pointer",
              border: `1px solid ${elegido ? "var(--azul)" : "var(--borde-2)"}`,
              background: elegido ? "var(--azul)" : "#fff",
              color: elegido ? "#fff" : "var(--marino)",
            }}
          >
            {texto}
          </button>
        );
      })}
    </div>
  );
}

/**
 * Cuestionario de RF10 (CU09 y CU12): 7 preguntas obligatorias, barra de progreso fija y los botones de la
 * ficha. Si quedan preguntas sin responder, marca cada una con "Esta pregunta es obligatoria".
 */
export default function Cuestionario({
  contexto,
  inicial = {},
  etiquetaGuardar,
  onGuardar,
  onCancelar,
}: {
  /** "Materia · Docente" para el encabezado fijo. */
  contexto: string;
  inicial?: Respuestas;
  etiquetaGuardar: string;
  /** Envía las respuestas; si la API las rechaza, lanza ErrorApi. */
  onGuardar: (respuestas: RespuestaDTO[]) => Promise<void>;
  onCancelar: () => void;
}) {
  const [respuestas, setRespuestas] = useState<Respuestas>(inicial);
  const [faltantes, setFaltantes] = useState<Record<number, string>>({});
  const [error, setError] = useState("");
  const [procesando, setProcesando] = useState(false);
  const respondidas = PREGUNTAS.length - sinResponder(respuestas).length;

  const responder = (id: number, valor: number | boolean) => {
    setRespuestas((r) => ({ ...r, [id]: valor }));
    setFaltantes((f) => Object.fromEntries(Object.entries(f).filter(([clave]) => Number(clave) !== id)));
  };

  const guardar = async (e: FormEvent) => {
    e.preventDefault();
    setError("");
    const sinValor = sinResponder(respuestas);
    if (sinValor.length > 0) {
      setFaltantes(Object.fromEntries(sinValor.map((id) => [id, MENSAJES.PREGUNTA_OBLIGATORIA])));
      document.getElementById(`pregunta-${sinValor[0]}`)?.focus();
      return;
    }
    setProcesando(true);
    try {
      await onGuardar(aRespuestasDTO(respuestas));
    } catch (ex) {
      if (ex instanceof ErrorApi && ex.estado === 400 && Object.keys(ex.errores).length > 0) {
        // La API informa "pregunta1" … "pregunta7" (decisión 55).
        setFaltantes(
          Object.fromEntries(Object.entries(ex.errores).map(([clave, texto]) => [Number(clave.replace(/\D/g, "")), texto])),
        );
      } else {
        setError(mensajeDe(ex));
      }
    } finally {
      setProcesando(false);
    }
  };

  return (
    <form onSubmit={guardar} noValidate style={{ display: "flex", flexDirection: "column", gap: 14 }}>
      <div style={{ position: "sticky", top: 0, zIndex: 2, background: "var(--fondo)", padding: "6px 0 10px", display: "flex", flexDirection: "column", gap: 8 }}>
        <div style={{ display: "flex", flexWrap: "wrap", justifyContent: "space-between", gap: 8, fontSize: 14 }}>
          <span style={{ fontWeight: 600, color: "var(--marino)" }}>{contexto}</span>
          <span style={{ color: "var(--texto-suave)" }} aria-live="polite">
            {respondidas} de {PREGUNTAS.length} respondidas
          </span>
        </div>
        <div style={{ height: 8, borderRadius: 99, background: "#DDE3EC", overflow: "hidden" }} aria-hidden="true">
          <div style={{ height: "100%", background: "var(--azul)", borderRadius: 99, width: `${(respondidas / PREGUNTAS.length) * 100}%`, transition: "width 0.2s" }} />
        </div>
      </div>
      {PREGUNTAS.map((p) => {
        const error = faltantes[p.id];
        const valor = respuestas[p.id];
        return (
          <fieldset
            key={p.id}
            id={`pregunta-${p.id}`}
            tabIndex={-1}
            style={{ margin: 0, background: "#fff", border: `1px solid ${error ? "#E2A39B" : "var(--borde)"}`, borderRadius: 16, padding: "18px 20px", display: "flex", flexDirection: "column", gap: 12 }}
          >
            <legend style={{ float: "left", width: "100%", padding: 0, display: "flex", gap: 12, font: "600 16px/1.4 var(--font-texto)", color: "var(--marino)" }}>
              <span style={{ color: "var(--azul)" }}>{p.id}</span>
              <span>{p.texto}</span>
            </legend>
            {p.tipo === "SI_NO" ? (
              <SiNo valor={typeof valor === "boolean" ? valor : undefined} onCambio={(v) => responder(p.id, v)} etiqueta={p.texto} />
            ) : (
              <SelectorAranias valor={typeof valor === "number" ? valor : undefined} onCambio={(v) => responder(p.id, v)} etiqueta={p.texto} />
            )}
            {error && (
              <span className="error-campo" style={{ fontWeight: 600 }}>
                {error}
              </span>
            )}
          </fieldset>
        );
      })}
      <ErrorGeneral texto={error} />
      <div className="botonera" style={{ paddingTop: 6 }}>
        <button type="button" className="btn ghost" onClick={onCancelar} disabled={procesando}>
          Cancelar
        </button>
        <button type="submit" className="btn" disabled={procesando}>
          {procesando ? "Guardando…" : etiquetaGuardar}
        </button>
      </div>
    </form>
  );
}
