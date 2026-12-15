"use client";

import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { useEffect, useState } from "react";
import { Aranias, Cargando, LeyendaValoraciones, Vacio } from "@/components/ui";
import { ErrorApi, mensajeDe, pedir } from "@/lib/api";
import { PREGUNTAS } from "@/lib/cuestionario";
import { arania, cantidadOpiniones, unDecimal } from "@/lib/formato";
import type { CaracteristicaDTO, DocenteMateriaDTO, PlanCarreraDTO, ResumenSiNoDTO, ValoracionDTO } from "@/lib/tipos";

/** Encabezado del docente, la materia y la carrera. */
interface Contexto {
  docente: string;
  materia: string;
  carrera: string;
}

/** Promedio y distribución de una característica puntuada. */
function TarjetaCaracteristica({ c }: { c: CaracteristicaDTO }) {
  const maximo = Math.max(...c.cantidadPorPuntuacion, 1);
  return (
    <article className="tarjeta" style={{ padding: 20, display: "flex", flexDirection: "column", gap: 14 }}>
      <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", gap: 12 }}>
        <h3 style={{ font: "600 15px var(--font-texto)" }}>{c.nombre}</h3>
        <span style={{ font: "700 24px var(--font-titulo)", color: "var(--azul)" }} aria-label={`Promedio ${unDecimal(c.promedio)}`}>
          {unDecimal(c.promedio)}
        </span>
      </div>
      <dl style={{ margin: 0, display: "flex", flexDirection: "column", gap: 6 }}>
        {[5, 4, 3, 2, 1].map((n) => {
          const cantidad = c.cantidadPorPuntuacion[n - 1] ?? 0;
          return (
            <div key={n} style={{ display: "flex", alignItems: "center", gap: 10, fontSize: 12, color: "var(--texto-suave)" }}>
              <dt style={{ width: 60 }}>{arania(n)}</dt>
              <div style={{ flex: 1, height: 8, borderRadius: 99, background: "var(--linea)", overflow: "hidden" }} aria-hidden="true">
                <div style={{ height: "100%", borderRadius: 99, background: "var(--azul)", width: `${Math.round((cantidad / maximo) * 100)}%` }} />
              </div>
              <dd style={{ margin: 0, width: 26, textAlign: "right", fontWeight: 600, color: "var(--texto-2)" }}>{cantidad}</dd>
            </div>
          );
        })}
      </dl>
    </article>
  );
}

/** Cantidades de Sí y No de una pregunta. */
function TarjetaSiNo({ r }: { r: ResumenSiNoDTO }) {
  const total = r.cantidadSi + r.cantidadNo;
  return (
    <article className="tarjeta" style={{ padding: 20, display: "flex", flexDirection: "column", gap: 14 }}>
      <h3 style={{ font: "600 15px var(--font-texto)", lineHeight: 1.4 }}>{r.pregunta}</h3>
      <div style={{ display: "flex", height: 12, borderRadius: 99, overflow: "hidden", background: "#C5CEDB" }} aria-hidden="true">
        <div style={{ background: "var(--azul)", width: `${total ? Math.round((r.cantidadSi / total) * 100) : 0}%` }} />
      </div>
      <div style={{ display: "flex", justifyContent: "space-between", fontSize: 14, color: "var(--texto-2)" }}>
        <span>
          <b>{r.cantidadSi}</b> Sí
        </span>
        <span>
          <b>{r.cantidadNo}</b> No
        </span>
      </div>
    </article>
  );
}

/** CU08 Consultar valoración de docente (anónima, con mínimo de 3 opiniones: RNF15). */
export default function Valoracion() {
  const parametros = useSearchParams();
  const idCarrera = parametros.get("carrera") ?? "";
  const idMateria = parametros.get("materia") ?? "";
  const dni = parametros.get("docente") ?? "";
  // Next.js conserva el estado de esta ruta entre visitas (cacheComponents) y pasar a otro docente solo cambia la
  // consulta de la dirección: la clave arma el detalle de cero para cada docente, así no queda la valoración del anterior.
  return <DetalleValoracion key={`${idCarrera}-${idMateria}-${dni}`} idCarrera={idCarrera} idMateria={idMateria} dni={dni} />;
}

function DetalleValoracion({ idCarrera, idMateria, dni }: { idCarrera: string; idMateria: string; dni: string }) {
  const router = useRouter();
  const [valoracion, setValoracion] = useState<ValoracionDTO | null>(null);
  const [contexto, setContexto] = useState<Contexto | null>(null);
  const [insuficiente, setInsuficiente] = useState("");
  const [error, setError] = useState("");

  useEffect(() => {
    // Sin carrera, materia y docente en la dirección (enlace roto o escrito a mano) no hay qué consultar: vuelve a la búsqueda.
    if (!idCarrera || !idMateria || !dni) {
      router.replace("/opiniones");
      return;
    }
    let vigente = true;
    const base = `/consultas/carreras/${idCarrera}/materias/${idMateria}`;
    pedir<ValoracionDTO>(`${base}/docentes/${dni}/valoracion`)
      .then((v) => {
        if (vigente) {
          setValoracion(v);
          setContexto({ docente: v.docente, materia: v.materia, carrera: v.carrera });
        }
      })
      .catch(async (e) => {
        if (!(e instanceof ErrorApi && e.estado === 422)) {
          if (vigente) setError(mensajeDe(e));
          return;
        }
        // Menos de 3 opiniones: la API no da el detalle, así que el encabezado se arma con el plan y los docentes.
        try {
          const [docentes, plan] = await Promise.all([
            pedir<DocenteMateriaDTO[]>(`${base}/docentes`),
            pedir<PlanCarreraDTO>(`/consultas/carreras/${idCarrera}/plan`),
          ]);
          const materia = plan.anios.flatMap((a) => a.materias).find((m) => String(m.id) === idMateria);
          if (vigente) {
            setContexto({
              docente: docentes.find((d) => d.dniDocente === dni)?.apellidoYNombre ?? "",
              materia: materia?.nombre ?? "",
              carrera: plan.carrera.nombre,
            });
          }
        } catch {
          // Si no se puede armar el encabezado, igual se informa que no hay opiniones suficientes.
        }
        if (vigente) setInsuficiente(e.message);
      });
    return () => {
      vigente = false;
    };
  }, [idCarrera, idMateria, dni, router]);

  const volver = `/opiniones?carrera=${idCarrera}&materia=${idMateria}`;
  const caracteristicas = valoracion?.caracteristicas ?? [];
  const nombreDe = (c: CaracteristicaDTO, i: number) => c.nombre || PREGUNTAS.filter((p) => p.tipo === "PUNTUACION")[i]?.caracteristica || "";

  return (
    <section style={{ display: "flex", flexDirection: "column", gap: 20 }}>
      <div>
        <Link href={volver} className="btn ghost">
          ← Volver a la materia
        </Link>
      </div>
      {error && <Vacio>{error}</Vacio>}
      {!error && !contexto && <Cargando />}
      {contexto && (
        <div className="hero" style={{ borderRadius: 20, padding: 32, flexDirection: "row", flexWrap: "wrap", gap: "24px 48px", alignItems: "center", justifyContent: "space-between" }}>
          <div style={{ display: "flex", flexDirection: "column", gap: 8 }}>
            <span className="volanta">Valoración del docente</span>
            <h1 style={{ font: "700 34px var(--font-titulo)" }}>{contexto.docente}</h1>
            <span style={{ fontSize: 15, color: "#C9D6EA" }}>
              {contexto.materia} · {contexto.carrera}
            </span>
          </div>
          {valoracion && valoracion.scoringGeneral !== null && (
            <div style={{ display: "flex", alignItems: "center", gap: 18, background: "var(--marino-2)", borderRadius: 16, padding: "18px 24px" }}>
              <span style={{ font: "700 56px var(--font-titulo)" }}>{unDecimal(valoracion.scoringGeneral)}</span>
              <div style={{ display: "flex", flexDirection: "column", gap: 6 }}>
                <Aranias valor={valoracion.scoringGeneral} tamanio={26} />
                <span style={{ fontSize: 13, color: "#B6C6DE" }}>Scoring general · {cantidadOpiniones(valoracion.cantidadOpiniones)}</span>
              </div>
            </div>
          )}
        </div>
      )}
      {insuficiente && <Vacio>{insuficiente}</Vacio>}
      {valoracion && (
        <>
          <h2 style={{ font: "700 20px var(--font-titulo)", marginTop: 8 }}>Características evaluadas</h2>
          <div style={{ display: "grid", gridTemplateColumns: "repeat(auto-fill, minmax(300px, 1fr))", gap: 14 }}>
            {caracteristicas.map((c, i) => (
              <TarjetaCaracteristica key={i} c={{ ...c, nombre: nombreDe(c, i) }} />
            ))}
          </div>
          <h2 style={{ font: "700 20px var(--font-titulo)", marginTop: 8 }}>Preguntas de Sí / No</h2>
          <div style={{ display: "grid", gridTemplateColumns: "repeat(auto-fill, minmax(300px, 1fr))", gap: 14 }}>
            {valoracion.preguntasSiNo.map((r) => (
              <TarjetaSiNo key={r.pregunta} r={r} />
            ))}
          </div>
          <LeyendaValoraciones extra="No se muestra la identidad de quienes opinaron." />
        </>
      )}
    </section>
  );
}
