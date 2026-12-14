"use client";

import { useState, type FormEvent } from "react";
import { EncabezadoPanel, FinDelCaso, useLista, useListado } from "@/components/admin";
import { Aviso, CampoSelect, Cargando, ErrorGeneral, Insignia, Modal } from "@/components/ui";
import { ErrorApi, mensajeDe, pedir } from "@/lib/api";
import { alfabetico, anioPlan } from "@/lib/formato";
import { MENSAJES } from "@/lib/mensajes";
import type { AsociacionCarreraMateriaDTO, CarreraDTO, MateriaDTO } from "@/lib/tipos";
import { sinErrores, Validador, type Errores } from "@/lib/validaciones";

const ANIOS = [1, 2, 3, 4, 5];

/** CU30 Asociar materia a carrera. */
function FormularioAsociacion({
  carreras,
  onAsociada,
  setAviso,
}: {
  carreras: CarreraDTO[];
  onAsociada: (idCarrera: number) => void;
  setAviso: (t: string) => void;
}) {
  const [materias] = useLista<MateriaDTO>("/admin/materias/activas");
  const [idCarrera, setIdCarrera] = useState("");
  const [idMateria, setIdMateria] = useState("");
  const [anio, setAnio] = useState("");
  const [errores, setErrores] = useState<Errores>({});
  const [error, setError] = useState("");
  const [procesando, setProcesando] = useState(false);

  const limpiar = () => {
    setIdCarrera("");
    setIdMateria("");
    setAnio("");
    setErrores({});
    setError("");
  };

  const guardar = async (e: FormEvent) => {
    e.preventDefault();
    const v = new Validador().obligatorio("idCarrera", idCarrera).obligatorio("idMateria", idMateria).obligatorio("anioPlan", anio).resultado();
    setErrores(v);
    setError("");
    if (!sinErrores(v)) return;
    setProcesando(true);
    try {
      await pedir("/admin/plan-estudio", {
        metodo: "POST",
        cuerpo: { idCarrera: Number(idCarrera), idMateria: Number(idMateria), anioPlan: Number(anio), materia: null, materiaActiva: true },
      });
      const carrera = Number(idCarrera);
      limpiar();
      setAviso(MENSAJES.MATERIA_ASOCIADA);
      onAsociada(carrera);
    } catch (ex) {
      if (ex instanceof ErrorApi && ex.estado === 400) setErrores(ex.errores);
      else setError(mensajeDe(ex));
    } finally {
      setProcesando(false);
    }
  };

  return (
    <form className="formulario-caja angosta" onSubmit={guardar} noValidate>
      <h2>Asociar materia a carrera</h2>
      <CampoSelect etiqueta="Carrera" value={idCarrera} onChange={(e) => setIdCarrera(e.target.value)} error={errores.idCarrera}>
        <option value="">Seleccioná una carrera</option>
        {carreras.map((c) => (
          <option key={c.id} value={c.id}>
            {c.nombre}
          </option>
        ))}
      </CampoSelect>
      <CampoSelect etiqueta="Materia" value={idMateria} onChange={(e) => setIdMateria(e.target.value)} error={errores.idMateria}>
        <option value="">Seleccioná una materia</option>
        {alfabetico(materias, (m) => m.nombre).map((m) => (
          <option key={m.id} value={m.id}>
            {m.nombre}
          </option>
        ))}
      </CampoSelect>
      <CampoSelect etiqueta="Año del plan de estudios" value={anio} onChange={(e) => setAnio(e.target.value)} error={errores.anioPlan}>
        <option value="">Seleccioná un año</option>
        {ANIOS.map((a) => (
          <option key={a} value={a}>
            {a}
          </option>
        ))}
      </CampoSelect>
      <ErrorGeneral texto={error} />
      <div className="botonera">
        <button
          type="button"
          className="btn ghost"
          disabled={procesando}
          onClick={() => {
            limpiar();
            setAviso(MENSAJES.ASOCIACION_CANCELADA);
          }}
        >
          Cancelar
        </button>
        <button type="submit" className="btn" disabled={procesando}>
          {procesando ? "Guardando…" : "Guardar"}
        </button>
      </div>
    </form>
  );
}

/** Modal "Modificar año" de CU31. */
function ModificarAnio({
  idCarrera,
  asociacion,
  onGuardado,
  onCancelar,
}: {
  idCarrera: number;
  asociacion: AsociacionCarreraMateriaDTO;
  onGuardado: () => void;
  onCancelar: () => void;
}) {
  const [anio, setAnio] = useState(String(asociacion.anioPlan));
  const [errores, setErrores] = useState<Errores>({});
  const [error, setError] = useState("");
  const [procesando, setProcesando] = useState(false);

  const guardar = async (e: FormEvent) => {
    e.preventDefault();
    setProcesando(true);
    setError("");
    try {
      await pedir("/admin/plan-estudio", {
        metodo: "PUT",
        cuerpo: { idCarrera, idMateria: asociacion.idMateria, anioPlan: Number(anio), materia: null, materiaActiva: true },
      });
      onGuardado();
    } catch (ex) {
      if (ex instanceof ErrorApi && ex.estado === 400) setErrores(ex.errores);
      else setError(mensajeDe(ex));
    } finally {
      setProcesando(false);
    }
  };

  return (
    <Modal titulo="Modificar asociación carrera-materia" onCancelar={onCancelar}>
      <form onSubmit={guardar} noValidate style={{ display: "flex", flexDirection: "column", gap: 16 }}>
        <p className="texto">
          <strong>{asociacion.materia}</strong>
        </p>
        <CampoSelect etiqueta="Año del plan de estudios" value={anio} onChange={(e) => setAnio(e.target.value)} error={errores.anioPlan}>
          {ANIOS.map((a) => (
            <option key={a} value={a}>
              {a}
            </option>
          ))}
        </CampoSelect>
        <ErrorGeneral texto={error} />
        <div className="botonera">
          <button type="button" className="btn ghost" onClick={onCancelar} disabled={procesando}>
            Cancelar
          </button>
          <button type="submit" className="btn" disabled={procesando}>
            {procesando ? "Guardando…" : "Guardar cambios"}
          </button>
        </div>
      </form>
    </Modal>
  );
}

/** CU30 Asociar materia a carrera y CU31 Modificar asociación carrera-materia. */
export default function Asociaciones() {
  const [activas] = useLista<CarreraDTO>("/admin/carreras/activas");
  const carreras = alfabetico(activas, (c) => c.nombre);
  const [aviso, setAviso] = useState("");
  const [idCarrera, setIdCarrera] = useState<number | null>(null);
  const asociaciones = useListado<AsociacionCarreraMateriaDTO>(idCarrera ? `/admin/plan-estudio/carreras/${idCarrera}` : null);
  const [modificar, setModificar] = useState<AsociacionCarreraMateriaDTO | null>(null);
  const nombreCarrera = carreras.find((c) => c.id === idCarrera)?.nombre ?? "";

  const ordenadas = [...(asociaciones.lista ?? [])].sort(
    (a, b) => a.anioPlan - b.anioPlan || (a.materia ?? "").localeCompare(b.materia ?? "", "es"),
  );

  return (
    <>
      <Aviso texto={aviso} onCerrar={() => setAviso("")} />
      <EncabezadoPanel titulo="Asociaciones carrera-materia" bajada="Asociá materias a una carrera e indicá el año del plan de estudios." />
      <div className="columnas">
        <FormularioAsociacion
          carreras={carreras}
          setAviso={setAviso}
          onAsociada={(c) => {
            if (c === idCarrera) asociaciones.recargar();
            else setIdCarrera(c);
          }}
        />
        <section className="tabla-caja ancha" aria-labelledby="titulo-plan">
          <div style={{ padding: "16px 16px 8px", display: "flex", flexDirection: "column", gap: 12 }}>
            <h2 id="titulo-plan" className="tabla-titulo" style={{ padding: 0 }}>
              Modificar asociación carrera-materia
            </h2>
            <CampoSelect etiqueta="Carrera" value={idCarrera ?? ""} onChange={(e) => setIdCarrera(Number(e.target.value) || null)}>
              <option value="">Seleccioná una carrera</option>
              {carreras.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.nombre}
                </option>
              ))}
            </CampoSelect>
            {asociaciones.mensaje && <FinDelCaso texto={asociaciones.mensaje} onAceptar={() => setIdCarrera(null)} />}
          </div>
          {asociaciones.cargando && <Cargando />}
          {asociaciones.lista && (
            <table className="t" style={{ minWidth: 460 }}>
              <caption className="solo-lectores">Materias de {nombreCarrera}</caption>
              <thead>
                <tr>
                  <th scope="col" style={{ width: "58%" }}>Materia</th>
                  <th scope="col" style={{ width: "17%" }}>Año</th>
                  <th scope="col" style={{ width: "25%" }}>Acción</th>
                </tr>
              </thead>
              <tbody>
                {ordenadas.map((a) => (
                  <tr key={a.idMateria}>
                    <td>
                      {a.materia} {!a.materiaActiva && <Insignia femenino />}
                    </td>
                    <td>{anioPlan(a.anioPlan)}</td>
                    <td>
                      <button type="button" className="btn ghost sm" onClick={() => { setAviso(""); setModificar(a); }}>
                        Modificar año
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </section>
      </div>

      {modificar && idCarrera && (
        <ModificarAnio
          idCarrera={idCarrera}
          asociacion={modificar}
          onGuardado={() => {
            setModificar(null);
            setAviso(MENSAJES.ASOCIACION_MODIFICADA);
            asociaciones.recargar();
          }}
          onCancelar={() => {
            setModificar(null);
            setAviso(MENSAJES.MODIFICACION_ASOCIACION_CANCELADA);
          }}
        />
      )}
    </>
  );
}
