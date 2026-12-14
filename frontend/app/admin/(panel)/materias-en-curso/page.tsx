"use client";

import { useState, type FormEvent } from "react";
import { EncabezadoPanel, FinDelCaso, useListado, type Listado } from "@/components/admin";
import { Aviso, Campo, CampoSelect, Cargando, Confirmacion, ErrorGeneral } from "@/components/ui";
import { ErrorApi, mensajeDe, pedir } from "@/lib/api";
import { alfabetico } from "@/lib/formato";
import { MENSAJES } from "@/lib/mensajes";
import type { AlumnoDTO, AsociacionCarreraMateriaDTO, MateriaEnCursoDTO } from "@/lib/tipos";
import { sinErrores, Validador, type Errores } from "@/lib/validaciones";

/** Pasos 2 a 5 de CU32 y CU33: buscar un alumno activo por legajo. */
function BuscarAlumno({ onEncontrado, onCancelar }: { onEncontrado: (a: AlumnoDTO) => void; onCancelar: () => void }) {
  const [legajo, setLegajo] = useState("");
  const [errores, setErrores] = useState<Errores>({});
  const [error, setError] = useState("");
  const [buscando, setBuscando] = useState(false);

  const buscar = async (e: FormEvent) => {
    e.preventDefault();
    const v = new Validador().legajo("legajo", legajo).resultado();
    setErrores(v);
    setError("");
    if (!sinErrores(v)) return;
    setBuscando(true);
    try {
      onEncontrado(await pedir<AlumnoDTO>(`/admin/materias-en-curso/alumnos/${Number(legajo)}`));
    } catch (ex) {
      if (ex instanceof ErrorApi && ex.estado === 400) setErrores(ex.errores);
      else setError(mensajeDe(ex));
    } finally {
      setBuscando(false);
    }
  };

  return (
    <form className="formulario-caja" onSubmit={buscar} noValidate style={{ maxWidth: 520 }}>
      <h2>Buscar alumno</h2>
      <Campo etiqueta="Legajo" inputMode="numeric" maxLength={5} value={legajo} onChange={(e) => setLegajo(e.target.value)} error={errores.legajo} autoFocus />
      <ErrorGeneral texto={error} />
      <div className="botonera">
        <button type="button" className="btn ghost" onClick={onCancelar} disabled={buscando}>
          Cancelar
        </button>
        <button type="submit" className="btn" disabled={buscando}>
          {buscando ? "Buscando…" : "Buscar"}
        </button>
      </div>
    </form>
  );
}

/** Pasos 6 a 12 de CU32: carrera del alumno, materia activa y registro. */
function RegistrarMateria({
  alumno,
  onRegistrada,
  onTerminar,
}: {
  alumno: AlumnoDTO;
  onRegistrada: () => void;
  onTerminar: (aviso: string) => void;
}) {
  const carreras = alumno.idsCarreras
    .map((id, i) => ({ id, nombre: alumno.carreras?.[i] ?? "" }))
    .sort((a, b) => a.nombre.localeCompare(b.nombre, "es"));
  const [idCarrera, setIdCarrera] = useState(carreras.length === 1 ? String(carreras[0].id) : "");
  const materias = useListado<AsociacionCarreraMateriaDTO>(idCarrera ? `/admin/plan-estudio/carreras/${idCarrera}/materias-activas` : null);
  const [idMateria, setIdMateria] = useState("");
  const [errores, setErrores] = useState<Errores>({});
  const [error, setError] = useState("");
  const [procesando, setProcesando] = useState(false);

  if (carreras.length === 0) {
    return <FinDelCaso texto={MENSAJES.ALUMNO_SIN_CARRERAS_ACTIVAS} onAceptar={() => onTerminar("")} />;
  }

  const guardar = async (e: FormEvent) => {
    e.preventDefault();
    const v = new Validador().obligatorio("idCarrera", idCarrera).obligatorio("idMateria", idMateria).resultado();
    setErrores(v);
    setError("");
    if (!sinErrores(v)) return;
    setProcesando(true);
    try {
      await pedir("/admin/materias-en-curso", {
        metodo: "POST",
        cuerpo: { id: null, legajo: alumno.legajo, idCarrera: Number(idCarrera), carrera: null, idMateria: Number(idMateria), materia: null },
      });
      setIdMateria("");
      onRegistrada();
    } catch (ex) {
      if (ex instanceof ErrorApi && ex.estado === 400) setErrores(ex.errores);
      else setError(mensajeDe(ex));
    } finally {
      setProcesando(false);
    }
  };

  return (
    <form className="formulario-caja angosta" onSubmit={guardar} noValidate>
      <h2>Registrar materia en curso</h2>
      <CampoSelect
        etiqueta="Carrera"
        value={idCarrera}
        onChange={(e) => {
          setIdCarrera(e.target.value);
          setIdMateria("");
          setError("");
        }}
        error={errores.idCarrera}
      >
        <option value="">Seleccioná una carrera</option>
        {carreras.map((c) => (
          <option key={c.id} value={c.id}>
            {c.nombre}
          </option>
        ))}
      </CampoSelect>
      {materias.cargando && <Cargando />}
      {materias.mensaje && <FinDelCaso texto={materias.mensaje} onAceptar={() => onTerminar("")} />}
      {materias.lista && (
        <CampoSelect etiqueta="Materia" value={idMateria} onChange={(e) => setIdMateria(e.target.value)} error={errores.idMateria}>
          <option value="">Seleccioná una materia</option>
          {alfabetico(materias.lista, (m) => m.materia ?? "").map((m) => (
            <option key={m.idMateria} value={m.idMateria ?? ""}>
              {m.materia}
            </option>
          ))}
        </CampoSelect>
      )}
      <ErrorGeneral texto={error} />
      <div className="botonera">
        <button type="button" className="btn ghost" onClick={() => onTerminar(MENSAJES.REGISTRO_MATERIA_EN_CURSO_CANCELADO)} disabled={procesando}>
          Cancelar
        </button>
        <button type="submit" className="btn" disabled={procesando || !materias.lista}>
          {procesando ? "Guardando…" : "Guardar"}
        </button>
      </div>
    </form>
  );
}

/** Pasos 6 a 11 de CU33: materias en curso del alumno con el botón "Quitar". */
function MateriasDelAlumno({
  alumno,
  materias,
  onQuitada,
  onTerminar,
}: {
  alumno: AlumnoDTO;
  materias: Listado<MateriaEnCursoDTO>;
  onQuitada: () => void;
  onTerminar: (aviso: string) => void;
}) {
  const [quitar, setQuitar] = useState<MateriaEnCursoDTO | null>(null);
  const [procesando, setProcesando] = useState(false);
  const [error, setError] = useState("");

  const confirmar = async () => {
    if (!quitar) return;
    setProcesando(true);
    setError("");
    try {
      await pedir(`/admin/materias-en-curso/${quitar.id}`, { metodo: "DELETE" });
      setQuitar(null);
      onQuitada();
    } catch (ex) {
      setError(mensajeDe(ex));
    } finally {
      setProcesando(false);
    }
  };

  const ordenadas = [...(materias.lista ?? [])].sort(
    (a, b) => (a.carrera ?? "").localeCompare(b.carrera ?? "", "es") || (a.materia ?? "").localeCompare(b.materia ?? "", "es"),
  );

  return (
    <section className="tabla-caja ancha" aria-labelledby="titulo-en-curso">
      <h2 id="titulo-en-curso" className="tabla-titulo">
        Materias en curso
      </h2>
      {materias.cargando && <Cargando />}
      {materias.mensaje && (
        <div style={{ padding: "0 16px 16px" }}>
          <FinDelCaso texto={materias.mensaje} />
        </div>
      )}
      {materias.lista && (
        <table className="t" style={{ minWidth: 460 }}>
          <caption className="solo-lectores">Materias en curso del legajo {alumno.legajo}</caption>
          <thead>
            <tr>
              <th scope="col" style={{ width: "42%" }}>Materia</th>
              <th scope="col" style={{ width: "40%" }}>Carrera</th>
              <th scope="col" style={{ width: "18%" }}>Acción</th>
            </tr>
          </thead>
          <tbody>
            {ordenadas.map((m) => (
              <tr key={m.id}>
                <td>{m.materia}</td>
                <td>{m.carrera}</td>
                <td>
                  <button type="button" className="btn danger sm" onClick={() => { setError(""); setQuitar(m); }}>
                    Quitar
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
      {quitar && (
        <Confirmacion
          titulo="Quitar materia en curso"
          texto={
            <>
              {MENSAJES.CONFIRMAR_QUITAR_MATERIA_EN_CURSO}
              <br />
              <strong>{quitar.materia}</strong> · {quitar.carrera}
            </>
          }
          procesando={procesando}
          error={error}
          onConfirmar={confirmar}
          onCancelar={() => {
            setQuitar(null);
            onTerminar(MENSAJES.QUITAR_MATERIA_EN_CURSO_CANCELADO);
          }}
        />
      )}
    </section>
  );
}

/**
 * CU32 Registrar materia en curso de alumno y CU33 Quitar materia en curso de alumno.
 *
 * <p>Los dos casos empiezan buscando al alumno por legajo, así que comparten la búsqueda: una vez
 * encontrado, se ve a la izquierda el registro y a la derecha sus materias en curso.</p>
 */
export default function MateriasEnCurso() {
  const [alumno, setAlumno] = useState<AlumnoDTO | null>(null);
  const [aviso, setAviso] = useState("");
  const materias = useListado<MateriaEnCursoDTO>(alumno ? `/admin/materias-en-curso/alumnos/${alumno.legajo}/materias` : null);
  const [busqueda, setBusqueda] = useState(0);

  const terminar = (texto: string) => {
    setAlumno(null);
    setAviso(texto);
    setBusqueda((b) => b + 1);
  };

  return (
    <>
      <Aviso texto={aviso} onCerrar={() => setAviso("")} />
      <EncabezadoPanel titulo="Materias en curso" bajada="Buscá un alumno por legajo para registrar o quitar las materias que cursa." />
      {!alumno ? (
        <BuscarAlumno
          key={busqueda}
          onEncontrado={(a) => {
            setAviso("");
            setAlumno(a);
          }}
          onCancelar={() => terminar(MENSAJES.REGISTRO_MATERIA_EN_CURSO_CANCELADO)}
        />
      ) : (
        <>
          <div className="tarjeta" style={{ display: "flex", flexWrap: "wrap", alignItems: "center", justifyContent: "space-between", gap: 12, marginBottom: 20 }}>
            <div>
              <div className="volanta">Legajo {alumno.legajo}</div>
              <strong style={{ fontSize: 18 }}>
                {alumno.apellido}, {alumno.nombre}
              </strong>
            </div>
            <button type="button" className="btn ghost sm" onClick={() => terminar("")}>
              Buscar otro alumno
            </button>
          </div>
          <div className="columnas">
            <RegistrarMateria
              key={`r${alumno.legajo}`}
              alumno={alumno}
              onTerminar={terminar}
              onRegistrada={() => {
                setAviso(MENSAJES.MATERIA_EN_CURSO_REGISTRADA);
                materias.recargar();
              }}
            />
            <MateriasDelAlumno
              alumno={alumno}
              materias={materias}
              onTerminar={(t) => setAviso(t)}
              onQuitada={() => {
                setAviso(MENSAJES.MATERIA_EN_CURSO_QUITADA);
                materias.recargar();
              }}
            />
          </div>
        </>
      )}
    </>
  );
}
