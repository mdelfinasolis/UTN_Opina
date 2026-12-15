"use client";

import { useRouter, useSearchParams } from "next/navigation";
import { useState } from "react";
import { Aranias, Avatar, CampoSelect, Cargando, Insignia, LeyendaValoraciones, Vacio } from "@/components/ui";
import { mensajeDe } from "@/lib/api";
import { alfabetico, anioPlan, cantidadOpiniones, inactivo, iniciales, unDecimal } from "@/lib/formato";
import { MENSAJES } from "@/lib/mensajes";
import type { CarreraDTO, DocenteMateriaDTO, MateriaDTO, PlanCarreraDTO } from "@/lib/tipos";
import { usePedido } from "@/lib/usePedido";

/** Tarjeta de un docente de la materia (CU07, paso 6). */
function TarjetaDocente({ d, onVer }: { d: DocenteMateriaDTO; onVer: () => void }) {
  return (
    <article className="tarjeta" style={{ padding: 20, display: "flex", flexDirection: "column", gap: 14 }}>
      <div style={{ display: "flex", justifyContent: "space-between", alignItems: "flex-start", gap: 8 }}>
        <div style={{ display: "flex", alignItems: "center", gap: 12 }}>
          <Avatar texto={iniciales(d.apellidoYNombre)} />
          <h3 style={{ font: "600 16px var(--font-texto)" }}>{d.apellidoYNombre}</h3>
        </div>
        {!d.activo && <Insignia />}
      </div>
      {d.opinionesSuficientes && d.scoringGeneral !== null ? (
        <div style={{ display: "flex", alignItems: "center", gap: 12 }}>
          <span style={{ font: "700 32px var(--font-titulo)", color: "var(--marino)" }}>{unDecimal(d.scoringGeneral)}</span>
          <div style={{ display: "flex", flexDirection: "column", gap: 2 }}>
            <Aranias valor={d.scoringGeneral} />
            <span style={{ fontSize: 12, color: "var(--texto-tenue)" }}>{cantidadOpiniones(d.cantidadOpiniones)}</span>
          </div>
        </div>
      ) : (
        <div style={{ fontSize: 14, color: "var(--texto-tenue)", background: "var(--fondo)", borderRadius: 10, padding: 12 }}>
          {MENSAJES.SIN_OPINIONES_SUFICIENTES}
        </div>
      )}
      <button type="button" className="btn ghost" onClick={onVer} style={{ marginTop: "auto" }}>
        Ver valoración
      </button>
    </article>
  );
}

/**
 * CU07 Consultar materias: carrera → años desplegables → materia → docentes con su scoring.
 * La carrera y la materia elegidas quedan en la URL, para volver desde la valoración (CU08).
 */
export default function ConsultarMaterias() {
  const router = useRouter();
  const parametros = useSearchParams();
  const idCarrera = Number(parametros.get("carrera")) || null;
  const idMateria = Number(parametros.get("materia")) || null;

  const pedidoCarreras = usePedido<CarreraDTO[]>("/consultas/carreras");
  const pedidoPlan = usePedido<PlanCarreraDTO>(idCarrera ? `/consultas/carreras/${idCarrera}/plan` : null);
  const pedidoDocentes = usePedido<DocenteMateriaDTO[]>(
    idCarrera && idMateria ? `/consultas/carreras/${idCarrera}/materias/${idMateria}/docentes` : null,
  );
  // Año abierto por el alumno; mientras no abra ni cierre ninguno, se abre el de la materia elegida.
  const [abiertoElegido, setAbiertoElegido] = useState<number | null | undefined>(undefined);

  const carreras = pedidoCarreras.datos ? alfabetico(pedidoCarreras.datos, (c) => c.nombre) : null;
  const plan = pedidoPlan.datos ?? null;
  const sinPlan = pedidoPlan.error ? mensajeDe(pedidoPlan.error) : "";
  const docentes = pedidoDocentes.datos ? alfabetico(pedidoDocentes.datos, (d) => d.apellidoYNombre) : null;
  const errorPedido = pedidoCarreras.error ?? pedidoDocentes.error;
  const error = errorPedido ? mensajeDe(errorPedido) : "";

  let materia: (MateriaDTO & { anio: number }) | null = null;
  for (const a of plan?.anios ?? []) {
    const m = a.materias.find((x) => x.id === idMateria);
    if (m) {
      materia = { ...m, anio: a.anio };
    }
  }
  const abierto = abiertoElegido !== undefined ? abiertoElegido : (materia?.anio ?? null);

  const ir = (carrera: number | null, materiaElegida: number | null) => {
    const q = new URLSearchParams();
    if (carrera) {
      q.set("carrera", String(carrera));
    }
    if (materiaElegida) {
      q.set("materia", String(materiaElegida));
    }
    if (carrera !== idCarrera) {
      setAbiertoElegido(undefined);
    }
    router.replace(`/opiniones${q.size ? `?${q}` : ""}`, { scroll: false });
  };

  const carrera = carreras?.find((c) => c.id === idCarrera);

  return (
    <section style={{ display: "flex", flexDirection: "column", gap: 24 }}>
      <div className="encabezado">
        <div style={{ maxWidth: 640 }}>
          <h1>Consultá materias y docentes</h1>
          <p>Elegí una carrera, abrí un año y mirá cómo valoran los alumnos a cada docente.</p>
        </div>
        <CampoSelect
          etiqueta="Carrera"
          estilo={{ flex: "0 1 380px" }}
          value={idCarrera ?? ""}
          onChange={(e) => ir(Number(e.target.value) || null, null)}
          disabled={!carreras}
        >
          <option value="">Seleccioná una carrera</option>
          {carreras?.map((c) => (
            <option key={c.id} value={c.id}>
              {c.nombre}
              {inactivo(c.estado) ? " (Inactiva)" : ""}
            </option>
          ))}
        </CampoSelect>
      </div>

      {error && <Vacio>{error}</Vacio>}
      {!carreras && !error && <Cargando />}
      {carreras && !idCarrera && <Vacio>Elegí una carrera para ver sus materias por año del plan de estudios.</Vacio>}
      {pedidoPlan.cargando && <Cargando />}
      {sinPlan && <Vacio>{sinPlan}</Vacio>}

      {plan && (
        <div style={{ display: "flex", flexWrap: "wrap", gap: 24, alignItems: "flex-start" }}>
          <nav
            aria-label={`Materias de ${carrera?.nombre ?? plan.carrera.nombre}`}
            className="tarjeta"
            style={{ flex: "1 1 300px", maxWidth: 380, padding: 8, display: "flex", flexDirection: "column" }}
          >
            {plan.anios.map((a) => {
              const estaAbierto = abierto === a.anio;
              return (
                <div key={a.anio} style={{ display: "flex", flexDirection: "column", borderBottom: "1px solid var(--linea)" }}>
                  <button
                    type="button"
                    aria-expanded={estaAbierto}
                    onClick={() => setAbiertoElegido(estaAbierto ? null : a.anio)}
                    style={{ display: "flex", justifyContent: "space-between", alignItems: "center", background: "none", border: 0, cursor: "pointer", padding: "14px 12px", minHeight: 48, font: "600 15px var(--font-texto)", color: "var(--marino)" }}
                  >
                    <span>{anioPlan(a.anio)}</span>
                    <span style={{ display: "flex", alignItems: "center", gap: 10, font: "500 13px var(--font-texto)", color: "var(--texto-tenue)" }}>
                      {a.materias.length === 1 ? "1 materia" : `${a.materias.length} materias`}
                      <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" aria-hidden="true" style={{ transform: estaAbierto ? "rotate(180deg)" : "none" }}>
                        <path d="m6 9 6 6 6-6" />
                      </svg>
                    </span>
                  </button>
                  {estaAbierto && (
                    <ul style={{ listStyle: "none", margin: 0, display: "flex", flexDirection: "column", gap: 2, padding: "0 6px 10px" }}>
                      {alfabetico(a.materias, (m: MateriaDTO) => m.nombre).map((m) => {
                        const elegida = m.id === idMateria;
                        return (
                          <li key={m.id}>
                            <button
                              type="button"
                              aria-current={elegida ? "true" : undefined}
                              onClick={() => ir(idCarrera, m.id)}
                              style={{ width: "100%", display: "flex", justifyContent: "space-between", alignItems: "center", gap: 8, textAlign: "left", border: 0, borderRadius: 10, padding: "10px 12px", minHeight: 44, cursor: "pointer", font: "500 14px var(--font-texto)", background: elegida ? "var(--azul)" : "transparent", color: elegida ? "#fff" : "#1F2937" }}
                            >
                              <span>{m.nombre}</span>
                              {inactivo(m.estado) && <Insignia femenino />}
                            </button>
                          </li>
                        );
                      })}
                    </ul>
                  )}
                </div>
              );
            })}
          </nav>

          <div style={{ flex: "999 1 560px", minWidth: 0, display: "flex", flexDirection: "column", gap: 16 }}>
            {!materia ? (
              <Vacio>Abrí un año y elegí una materia para ver a sus docentes.</Vacio>
            ) : (
              <>
                <div className="hero">
                  <span className="volanta">
                    {anioPlan(materia.anio)} · {plan.carrera.nombre}
                  </span>
                  <h2 style={{ font: "700 28px var(--font-titulo)" }}>
                    {materia.nombre} {inactivo(materia.estado) && <Insignia femenino />}
                  </h2>
                  {materia.descripcion && <p style={{ fontSize: 15, lineHeight: 1.55, color: "#C9D6EA" }}>{materia.descripcion}</p>}
                </div>
                {!docentes && !error && <Cargando />}
                {docentes && docentes.length === 0 && <Vacio>{MENSAJES.SIN_DOCENTES_ASOCIADOS}</Vacio>}
                {docentes && docentes.length > 0 && (
                  <>
                    <div style={{ display: "grid", gridTemplateColumns: "repeat(auto-fill, minmax(260px, 1fr))", gap: 14 }}>
                      {docentes.map((d) => (
                        <TarjetaDocente
                          key={d.dniDocente}
                          d={d}
                          onVer={() =>
                            router.push(`/opiniones/valoracion?carrera=${idCarrera}&materia=${idMateria}&docente=${d.dniDocente}`)
                          }
                        />
                      ))}
                    </div>
                    <LeyendaValoraciones />
                  </>
                )}
              </>
            )}
          </div>
        </div>
      )}
    </section>
  );
}
