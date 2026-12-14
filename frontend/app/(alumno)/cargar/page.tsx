"use client";

import Link from "next/link";
import { useState } from "react";
import Cuestionario from "@/components/Cuestionario";
import { Aviso, Avatar, Cargando, ErrorGeneral } from "@/components/ui";
import { ErrorApi, mensajeDe, pedir } from "@/lib/api";
import { alfabetico, iniciales } from "@/lib/formato";
import { MENSAJES } from "@/lib/mensajes";
import type { DocenteDTO, MateriaEnCursoDTO, RespuestaDTO } from "@/lib/tipos";
import { usePedido } from "@/lib/usePedido";

/** Paso de la carga (CU09). */
type Paso = 1 | 2 | 3 | 4;

/** Indicador de pasos Materia → Docente → Cuestionario. */
function Pasos({ paso }: { paso: Paso }) {
  return (
    <ol style={{ listStyle: "none", margin: 0, padding: 0, display: "grid", gridTemplateColumns: "repeat(3, minmax(0, 1fr))", gap: 10 }}>
      {["Materia", "Docente", "Cuestionario"].map((texto, i) => {
        const n = i + 1;
        const hecho = paso > n;
        const activo = paso >= n;
        return (
          <li key={texto} aria-current={paso === n ? "step" : undefined} className="tarjeta" style={{ display: "flex", alignItems: "center", gap: 10, borderRadius: 12, padding: "10px 14px" }}>
            <span style={{ width: 28, height: 28, borderRadius: "50%", display: "flex", alignItems: "center", justifyContent: "center", font: "700 13px var(--font-texto)", background: activo ? "var(--azul)" : "#E6EAF0", color: activo ? "#fff" : "var(--texto-suave)", flex: "none" }}>
              {hecho ? "✓" : n}
            </span>
            <span style={{ font: "600 14px var(--font-texto)", color: "var(--texto-2)" }}>{texto}</span>
          </li>
        );
      })}
    </ol>
  );
}

/** CU09 Registrar opinión, con CU10 Verificar opinión existente al elegir el docente. */
export default function CargarOpinion() {
  const [paso, setPaso] = useState<Paso>(1);
  const [aviso, setAviso] = useState("");
  const pedidoMaterias = usePedido<MateriaEnCursoDTO[]>("/opiniones/materias-en-curso");
  const materias = pedidoMaterias.datos ?? null;
  const [materia, setMateria] = useState<MateriaEnCursoDTO | null>(null);
  const [docentes, setDocentes] = useState<DocenteDTO[] | null>(null);
  const [docente, setDocente] = useState<DocenteDTO | null>(null);
  const [existente, setExistente] = useState(false);
  const [verificando, setVerificando] = useState(false);
  const [errorPaso, setError] = useState("");
  const error = errorPaso || (pedidoMaterias.error ? mensajeDe(pedidoMaterias.error) : "");


  const reiniciar = (texto = "") => {
    setPaso(1);
    setMateria(null);
    setDocentes(null);
    setDocente(null);
    setExistente(false);
    setError("");
    setAviso(texto);
  };

  const elegirMateria = async (m: MateriaEnCursoDTO) => {
    setAviso("");
    setMateria(m);
    setDocentes(null);
    setExistente(false);
    setError("");
    setPaso(2);
    try {
      const lista = await pedir<DocenteDTO[]>("/opiniones/docentes", {
        parametros: { idCarrera: m.idCarrera, idMateria: m.idMateria },
      });
      setDocentes(alfabetico(lista, (d) => `${d.apellido} ${d.nombre}`));
    } catch (e) {
      setError(mensajeDe(e));
    }
  };

  /** CU10: si ya opinó sobre esa combinación, no se muestra el cuestionario (CU09, alt. 7). */
  const elegirDocente = async (d: DocenteDTO) => {
    if (!materia) {
      return;
    }
    setVerificando(true);
    setError("");
    try {
      const yaExiste = await pedir<boolean>("/opiniones/existe", {
        parametros: { dniDocente: d.dni, idCarrera: materia.idCarrera, idMateria: materia.idMateria },
      });
      if (yaExiste) {
        setExistente(true);
      } else {
        setDocente(d);
        setPaso(3);
      }
    } catch (e) {
      setError(mensajeDe(e));
    } finally {
      setVerificando(false);
    }
  };

  const guardar = async (respuestas: RespuestaDTO[]) => {
    if (!materia || !docente) {
      return;
    }
    try {
      await pedir("/opiniones", {
        metodo: "POST",
        cuerpo: { idOpinion: null, dniDocente: docente.dni, idCarrera: materia.idCarrera, idMateria: materia.idMateria, respuestas },
      });
      setPaso(4);
    } catch (e) {
      if (e instanceof ErrorApi && e.estado === 409) {
        setPaso(2);
        setDocente(null);
        setExistente(true);
        return;
      }
      throw e;
    }
  };

  const porCarrera = alfabetico(
    Object.entries(
      (materias ?? []).reduce<Record<string, MateriaEnCursoDTO[]>>((grupos, m) => {
        (grupos[m.carrera ?? ""] ??= []).push(m);
        return grupos;
      }, {}),
    ),
    ([carrera]) => carrera,
  );

  const nombreDocente = (d: DocenteDTO) => `${d.apellido}, ${d.nombre}`;
  const contexto = materia && docente ? `${materia.materia} · ${nombreDocente(docente)}` : "";

  return (
    <section style={{ display: "flex", flexDirection: "column", gap: 24, maxWidth: 860, width: "100%", margin: "0 auto" }}>
      <Aviso texto={aviso} onCerrar={() => setAviso("")} />
      <div className="encabezado">
        <div>
          <h1>Cargar opinión</h1>
          <p>Elegí una materia que estés cursando y el docente sobre el que querés opinar. Tu opinión es anónima.</p>
        </div>
      </div>

      {paso < 4 && materias !== null && materias.length > 0 && <Pasos paso={paso} />}

      {paso === 1 && (
        <>
          {!materias && !error && <Cargando />}
          <ErrorGeneral texto={error} />
          {materias?.length === 0 && (
            <div className="vacio" style={{ display: "flex", flexDirection: "column", gap: 16, alignItems: "center" }}>
              <span role="status">{MENSAJES.SIN_MATERIAS_EN_CURSO}</span>
              <Link href="/opiniones" className="btn">
                Aceptar
              </Link>
            </div>
          )}
          {porCarrera.map(([carrera, lista]) => (
            <div key={carrera} style={{ display: "flex", flexDirection: "column", gap: 10 }}>
              <h2 className="seccion-titulo">{carrera}</h2>
              <div style={{ display: "grid", gridTemplateColumns: "repeat(auto-fill, minmax(240px, 1fr))", gap: 10 }}>
                {alfabetico(lista, (m) => m.materia ?? "").map((m) => (
                  <button key={m.id} type="button" className="pick" onClick={() => elegirMateria(m)}>
                    {m.materia}
                  </button>
                ))}
              </div>
            </div>
          ))}
        </>
      )}

      {paso === 2 && materia && (
        <div style={{ display: "flex", flexDirection: "column", gap: 14 }}>
          <div style={{ display: "flex", flexWrap: "wrap", justifyContent: "space-between", alignItems: "center", gap: 10 }}>
            <span style={{ font: "600 16px var(--font-texto)", color: "var(--marino)" }}>
              {materia.materia} · {materia.carrera}
            </span>
            <button type="button" className="link" onClick={() => reiniciar()}>
              Cambiar materia
            </button>
          </div>
          {existente && (
            <div role="alert" className="alerta">
              <span>{MENSAJES.OPINION_EXISTENTE}</span>
              <div style={{ display: "flex", gap: 8, flexWrap: "wrap" }}>
                <Link href="/mis-opiniones" className="btn ghost" style={{ minHeight: 40 }}>
                  Ir a Mis opiniones
                </Link>
                <button type="button" className="btn" style={{ minHeight: 40 }} onClick={() => reiniciar()}>
                  Aceptar
                </button>
              </div>
            </div>
          )}
          <ErrorGeneral texto={error} />
          {!docentes && !error && <Cargando />}
          {docentes?.length === 0 && (
            <div className="vacio" style={{ display: "flex", flexDirection: "column", gap: 16, alignItems: "center" }}>
              <span role="status">{MENSAJES.SIN_DOCENTES_PARA_OPINAR}</span>
              <button type="button" className="btn" onClick={() => reiniciar()}>
                Aceptar
              </button>
            </div>
          )}
          {!existente && docentes && docentes.length > 0 && (
            <>
              <div style={{ display: "grid", gridTemplateColumns: "repeat(auto-fill, minmax(240px, 1fr))", gap: 10 }}>
                {docentes.map((d) => (
                  <button key={d.dni} type="button" className="pick" disabled={verificando} onClick={() => elegirDocente(d)} style={{ display: "flex", alignItems: "center", gap: 12 }}>
                    <Avatar texto={iniciales(nombreDocente(d))} tamanio={40} />
                    <span>{nombreDocente(d)}</span>
                  </button>
                ))}
              </div>
              <div className="botonera">
                <button type="button" className="btn ghost" onClick={() => reiniciar(MENSAJES.CARGA_OPINION_CANCELADA)}>
                  Cancelar
                </button>
              </div>
            </>
          )}
        </div>
      )}

      {paso === 3 && materia && docente && (
        <Cuestionario
          contexto={contexto}
          etiquetaGuardar="Guardar opinión"
          onGuardar={guardar}
          onCancelar={() => reiniciar(MENSAJES.CARGA_OPINION_CANCELADA)}
        />
      )}

      {paso === 4 && (
        <div role="status" className="tarjeta" style={{ borderRadius: 20, padding: 40, display: "flex", flexDirection: "column", alignItems: "center", gap: 14, textAlign: "center" }}>
          <div style={{ width: 72, height: 72, borderRadius: "50%", background: "var(--azul-claro)", display: "flex", alignItems: "center", justifyContent: "center" }}>
            <svg width="34" height="34" viewBox="0 0 24 24" fill="none" stroke="#1B4F9C" strokeWidth="2.4" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
              <path d="M5 12.5 10 17 19 7" />
            </svg>
          </div>
          <h2 style={{ font: "700 26px var(--font-titulo)" }}>{MENSAJES.OPINION_REGISTRADA}</h2>
          <p style={{ fontSize: 15, color: "var(--texto-suave)", maxWidth: 460 }}>
            Gracias por sumar tu experiencia. Ayuda a otros alumnos a elegir con más información.
          </p>
          <div style={{ display: "flex", flexWrap: "wrap", gap: 10, justifyContent: "center" }}>
            <Link href="/mis-opiniones" className="btn ghost">
              Ver mis opiniones
            </Link>
            <button type="button" className="btn" autoFocus onClick={() => { reiniciar(); pedidoMaterias.recargar(); }}>
              Aceptar
            </button>
          </div>
        </div>
      )}
    </section>
  );
}
