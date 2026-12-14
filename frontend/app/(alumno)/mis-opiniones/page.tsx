"use client";

import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { useState } from "react";
import { Aranias, Aviso, CampoSelect, Cargando, Vacio } from "@/components/ui";
import { mensajeDe } from "@/lib/api";
import { PREGUNTAS } from "@/lib/cuestionario";
import { alfabetico, anioPlan } from "@/lib/formato";
import { MENSAJES } from "@/lib/mensajes";
import type { CarreraDTO, OpinionPropiaDTO } from "@/lib/tipos";
import { useAviso } from "@/lib/useAviso";
import { usePedido } from "@/lib/usePedido";

/** Respuestas registradas de una opinión (CU11, paso 8). */
function DetalleOpinion({ o, idCarrera }: { o: OpinionPropiaDTO; idCarrera: number }) {
  return (
    <article className="tarjeta" style={{ flex: "999 1 560px", minWidth: 0, borderRadius: 18, padding: 24, display: "flex", flexDirection: "column", gap: 16 }}>
      <div style={{ display: "flex", flexWrap: "wrap", justifyContent: "space-between", alignItems: "flex-start", gap: 12 }}>
        <div style={{ display: "flex", flexDirection: "column", gap: 4 }}>
          <h2 style={{ font: "700 22px var(--font-titulo)" }}>{o.docente}</h2>
          <span style={{ fontSize: 14, color: "var(--texto-suave)" }}>
            {o.materia} · {anioPlan(o.anioPlan)} · {o.carrera}
          </span>
        </div>
        {o.modificable && (
          <Link href={`/mis-opiniones/${o.idOpinion}/modificar?carrera=${idCarrera}`} className="btn">
            Modificar
          </Link>
        )}
      </div>
      {!o.modificable && (
        <div style={{ background: "var(--fondo)", borderRadius: 12, padding: "12px 14px", fontSize: 14, color: "#3B4352" }}>
          Esta opinión no puede modificarse porque la carrera, la materia o el docente se encuentran inactivos, o el
          docente no tiene una asignación activa en esta materia y carrera.
        </div>
      )}
      <dl style={{ margin: 0, display: "flex", flexDirection: "column" }}>
        {PREGUNTAS.map((p) => {
          const r = o.respuestas.find((x) => x.idPregunta === p.id);
          return (
            <div key={p.id} style={{ display: "flex", flexWrap: "wrap", justifyContent: "space-between", alignItems: "center", gap: "8px 20px", padding: "12px 0", borderBottom: "1px solid var(--linea)" }}>
              <dt style={{ flex: "1 1 320px", fontSize: 14, lineHeight: 1.45, color: "var(--texto-2)" }}>{p.texto}</dt>
              <dd style={{ margin: 0 }}>
                {p.tipo === "SI_NO" ? (
                  <span style={{ font: "600 13px var(--font-texto)", padding: "6px 14px", borderRadius: 999, background: "var(--azul-claro)", color: "var(--marino)" }}>
                    {r?.valorSiNo ? "Sí" : "No"}
                  </span>
                ) : (
                  <Aranias valor={r?.aranias ?? 0} />
                )}
              </dd>
            </div>
          );
        })}
      </dl>
    </article>
  );
}

/** CU11 Consultar opiniones propias: carrera → año → materia y docente → respuestas. */
export default function MisOpiniones() {
  const router = useRouter();
  const parametros = useSearchParams();
  const [aviso, setAviso] = useAviso();
  const pedidoCarreras = usePedido<CarreraDTO[]>("/mis-opiniones/carreras");
  const carreras = pedidoCarreras.datos ? alfabetico(pedidoCarreras.datos, (c) => c.nombre) : null;
  const [cerrados, setCerrados] = useState<number[]>([]);

  const idCarrera = Number(parametros.get("carrera")) || carreras?.[0]?.id || null;
  const idOpinion = Number(parametros.get("opinion")) || null;
  const pedidoOpiniones = usePedido<OpinionPropiaDTO[]>(idCarrera ? "/mis-opiniones" : null, { idCarrera });
  const opiniones = pedidoOpiniones.datos ?? null;
  const errorPedido = pedidoCarreras.error ?? pedidoOpiniones.error;
  const error = errorPedido ? mensajeDe(errorPedido) : "";

  const grupos = new Map<number, OpinionPropiaDTO[]>();
  (opiniones ?? []).forEach((o) => grupos.set(o.anioPlan, [...(grupos.get(o.anioPlan) ?? []), o]));
  const porAnio = [...grupos.entries()]
    .sort(([a], [b]) => a - b)
    .map(([anio, lista]) => [anio, alfabetico(lista, (o) => `${o.materia} ${o.docente}`)] as const);

  const elegida = opiniones?.find((o) => o.idOpinion === idOpinion) ?? null;

  const ir = (carrera: number | null, opinion: number | null) => {
    const q = new URLSearchParams();
    if (carrera) q.set("carrera", String(carrera));
    if (opinion) q.set("opinion", String(opinion));
    router.replace(`/mis-opiniones?${q}`, { scroll: false });
  };

  if (error) {
    return <Vacio>{error}</Vacio>;
  }
  if (!carreras) {
    return <Cargando />;
  }

  return (
    <section style={{ display: "flex", flexDirection: "column", gap: 24 }}>
      <Aviso texto={aviso} onCerrar={() => setAviso("")} />
      <div className="encabezado">
        <div>
          <h1>Mis opiniones</h1>
          <p>
            {opiniones
              ? opiniones.length === 1
                ? "1 opinión en esta carrera."
                : `${opiniones.length} opiniones en esta carrera.`
              : "Consultá las opiniones que registraste."}
          </p>
        </div>
        {carreras.length > 0 && (
          <CampoSelect etiqueta="Carrera" estilo={{ flex: "0 1 380px" }} value={idCarrera ?? ""} onChange={(e) => ir(Number(e.target.value), null)}>
            {carreras.map((c) => (
              <option key={c.id} value={c.id}>
                {c.nombre}
              </option>
            ))}
          </CampoSelect>
        )}
      </div>

      {carreras.length === 0 && (
        <div className="vacio" style={{ display: "flex", flexDirection: "column", gap: 16, alignItems: "center" }}>
          <span role="status">{MENSAJES.SIN_OPINIONES_PROPIAS}</span>
          <Link href="/opiniones" className="btn">
            Aceptar
          </Link>
        </div>
      )}

      {carreras.length > 0 && !opiniones && <Cargando />}

      {opiniones && (
        <div style={{ display: "flex", flexWrap: "wrap", gap: 24, alignItems: "flex-start" }}>
          <nav aria-label="Opiniones por año" style={{ flex: "1 1 300px", maxWidth: 380, display: "flex", flexDirection: "column", gap: 16 }}>
            {porAnio.map(([anio, lista]) => {
              const abierto = !cerrados.includes(anio);
              return (
                <div key={anio} style={{ display: "flex", flexDirection: "column", gap: 8 }}>
                  <button
                    type="button"
                    aria-expanded={abierto}
                    className="seccion-titulo"
                    onClick={() => setCerrados((c) => (abierto ? [...c, anio] : c.filter((x) => x !== anio)))}
                    style={{ background: "none", border: 0, padding: 0, minHeight: 32, cursor: "pointer", textAlign: "left", display: "flex", justifyContent: "space-between", alignItems: "center" }}
                  >
                    {anioPlan(anio)}
                    <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" aria-hidden="true" style={{ transform: abierto ? "rotate(180deg)" : "none" }}>
                      <path d="m6 9 6 6 6-6" />
                    </svg>
                  </button>
                  {abierto &&
                    lista.map((o) => {
                      const sel = o.idOpinion === elegida?.idOpinion;
                      return (
                        <button
                          key={o.idOpinion}
                          type="button"
                          aria-current={sel ? "true" : undefined}
                          onClick={() => ir(idCarrera, o.idOpinion)}
                          style={{ textAlign: "left", borderRadius: 12, padding: "14px 16px", minHeight: 48, cursor: "pointer", display: "flex", flexDirection: "column", gap: 4, border: `1px solid ${sel ? "var(--azul)" : "var(--borde)"}`, background: sel ? "var(--azul-claro)" : "#fff" }}
                        >
                          <span style={{ font: "600 15px var(--font-texto)", color: "var(--marino)" }}>{o.materia}</span>
                          <span style={{ font: "400 13px var(--font-texto)", color: "var(--texto-suave)" }}>{o.docente}</span>
                        </button>
                      );
                    })}
                </div>
              );
            })}
          </nav>
          {elegida && idCarrera ? (
            <DetalleOpinion o={elegida} idCarrera={idCarrera} />
          ) : (
            <div style={{ flex: "999 1 560px", minWidth: 0 }}>
              <Vacio>Elegí una materia y un docente para ver tu opinión.</Vacio>
            </div>
          )}
        </div>
      )}
    </section>
  );
}
