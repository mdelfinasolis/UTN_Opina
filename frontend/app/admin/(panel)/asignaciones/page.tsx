"use client";

import { useState, type FormEvent } from "react";
import { EncabezadoPanel, FinDelCaso, useLista, useListado } from "@/components/admin";
import { Aviso, CampoSelect, Cargando, Confirmacion, ErrorGeneral } from "@/components/ui";
import { ErrorApi, mensajeDe, pedir } from "@/lib/api";
import { alfabetico } from "@/lib/formato";
import { MENSAJES } from "@/lib/mensajes";
import type { AsignacionDTO, AsociacionCarreraMateriaDTO, CarreraDTO, DocenteDTO } from "@/lib/tipos";
import { sinErrores, Validador, type Errores } from "@/lib/validaciones";

/** Campos "Carrera" y "Materia" de CU34 y CU35: la materia se elige entre las activas de la carrera. */
function CarreraYMateria({
  carreras,
  idCarrera,
  idMateria,
  errores,
  onCarrera,
  onMateria,
  onSinMaterias,
}: {
  carreras: CarreraDTO[];
  idCarrera: string;
  idMateria: string;
  errores: Errores;
  onCarrera: (id: string) => void;
  onMateria: (id: string) => void;
  onSinMaterias: () => void;
}) {
  const materias = useListado<AsociacionCarreraMateriaDTO>(idCarrera ? `/admin/plan-estudio/carreras/${idCarrera}/materias-activas` : null);
  return (
    <>
      <CampoSelect etiqueta="Carrera" value={idCarrera} onChange={(e) => onCarrera(e.target.value)} error={errores.idCarrera}>
        <option value="">Seleccioná una carrera</option>
        {carreras.map((c) => (
          <option key={c.id} value={c.id}>
            {c.nombre}
          </option>
        ))}
      </CampoSelect>
      {materias.cargando && <Cargando />}
      {materias.mensaje && <FinDelCaso texto={materias.mensaje} onAceptar={onSinMaterias} />}
      {materias.lista && (
        <CampoSelect etiqueta="Materia" value={idMateria} onChange={(e) => onMateria(e.target.value)} error={errores.idMateria}>
          <option value="">Seleccioná una materia</option>
          {alfabetico(materias.lista, (m) => m.materia ?? "").map((m) => (
            <option key={m.idMateria} value={m.idMateria ?? ""}>
              {m.materia}
            </option>
          ))}
        </CampoSelect>
      )}
    </>
  );
}

/** CU34 Asignar docente a materia. */
function FormularioAsignacion({
  carreras,
  setAviso,
  onAsignada,
}: {
  carreras: CarreraDTO[];
  setAviso: (t: string) => void;
  onAsignada: (idCarrera: string, idMateria: string) => void;
}) {
  const [activos] = useLista<DocenteDTO>("/admin/docentes/activos");
  const docentes = [...activos].sort(
    (a, b) => a.apellido.localeCompare(b.apellido, "es") || a.nombre.localeCompare(b.nombre, "es"),
  );
  const [idCarrera, setIdCarrera] = useState("");
  const [idMateria, setIdMateria] = useState("");
  const [dni, setDni] = useState("");
  const [errores, setErrores] = useState<Errores>({});
  const [error, setError] = useState("");
  const [procesando, setProcesando] = useState(false);

  const limpiar = () => {
    setIdCarrera("");
    setIdMateria("");
    setDni("");
    setErrores({});
    setError("");
  };

  const guardar = async (e: FormEvent) => {
    e.preventDefault();
    const v = new Validador().obligatorio("idCarrera", idCarrera).obligatorio("idMateria", idMateria).obligatorio("dniDocente", dni).resultado();
    setErrores(v);
    setError("");
    if (!sinErrores(v)) return;
    setProcesando(true);
    try {
      await pedir("/admin/asignaciones", {
        metodo: "POST",
        cuerpo: { id: null, dniDocente: dni, docente: null, idCarrera: Number(idCarrera), idMateria: Number(idMateria) },
      });
      const [c, m] = [idCarrera, idMateria];
      limpiar();
      setAviso(MENSAJES.DOCENTE_ASIGNADO);
      onAsignada(c, m);
    } catch (ex) {
      if (ex instanceof ErrorApi && ex.estado === 400) setErrores(ex.errores);
      else setError(mensajeDe(ex));
    } finally {
      setProcesando(false);
    }
  };

  return (
    <form className="formulario-caja angosta" onSubmit={guardar} noValidate>
      <h2>Asignar docente a materia</h2>
      <CarreraYMateria
        carreras={carreras}
        idCarrera={idCarrera}
        idMateria={idMateria}
        errores={errores}
        onCarrera={(c) => {
          setIdCarrera(c);
          setIdMateria("");
          setError("");
        }}
        onMateria={setIdMateria}
        onSinMaterias={limpiar}
      />
      {idCarrera && (
        <CampoSelect etiqueta="Docente" value={dni} onChange={(e) => setDni(e.target.value)} error={errores.dniDocente}>
          <option value="">Seleccioná un docente</option>
          {docentes.map((d) => (
            <option key={d.dni} value={d.dni}>
              {d.apellido}, {d.nombre}
            </option>
          ))}
        </CampoSelect>
      )}
      <ErrorGeneral texto={error} />
      <div className="botonera">
        <button
          type="button"
          className="btn ghost"
          disabled={procesando}
          onClick={() => {
            limpiar();
            setAviso(MENSAJES.ASIGNACION_CANCELADA);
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

/** Materia y carrera de las que se listan las asignaciones activas (CU35). */
interface Consulta {
  idCarrera: string;
  idMateria: string;
}

/** CU35 Desactivar asignación docente. */
function DesactivarAsignacion({
  carreras,
  consulta,
  setConsulta,
  setAviso,
}: {
  carreras: CarreraDTO[];
  consulta: Consulta | null;
  setConsulta: (c: Consulta | null) => void;
  setAviso: (t: string) => void;
}) {
  const [idCarrera, setIdCarrera] = useState(consulta?.idCarrera ?? "");
  const [idMateria, setIdMateria] = useState(consulta?.idMateria ?? "");
  const [errores, setErrores] = useState<Errores>({});
  const asignaciones = useListado<AsignacionDTO>(
    consulta ? `/admin/asignaciones?idCarrera=${consulta.idCarrera}&idMateria=${consulta.idMateria}` : null,
  );
  const [desactivar, setDesactivar] = useState<AsignacionDTO | null>(null);
  const [procesando, setProcesando] = useState(false);
  const [error, setError] = useState("");

  const buscar = (e: FormEvent) => {
    e.preventDefault();
    const v = new Validador().obligatorio("idCarrera", idCarrera).obligatorio("idMateria", idMateria).resultado();
    setErrores(v);
    if (sinErrores(v)) setConsulta({ idCarrera, idMateria });
  };

  const reiniciar = () => {
    setIdCarrera("");
    setIdMateria("");
    setErrores({});
    setConsulta(null);
  };

  const confirmar = async () => {
    if (!desactivar) return;
    setProcesando(true);
    setError("");
    try {
      await pedir(`/admin/asignaciones/${desactivar.id}/desactivacion`, { metodo: "POST" });
      setDesactivar(null);
      setAviso(MENSAJES.ASIGNACION_DESACTIVADA);
      asignaciones.recargar();
    } catch (ex) {
      setError(mensajeDe(ex));
    } finally {
      setProcesando(false);
    }
  };

  return (
    <section className="tabla-caja ancha" aria-labelledby="titulo-asignaciones">
      <form onSubmit={buscar} noValidate style={{ padding: "16px 16px 8px", display: "flex", flexDirection: "column", gap: 12 }}>
        <h2 id="titulo-asignaciones" className="tabla-titulo" style={{ padding: 0 }}>
          Desactivar asignación docente
        </h2>
        <CarreraYMateria
          carreras={carreras}
          idCarrera={idCarrera}
          idMateria={idMateria}
          errores={errores}
          onCarrera={(c) => {
            setIdCarrera(c);
            setIdMateria("");
            setConsulta(null);
          }}
          onMateria={(m) => {
            setIdMateria(m);
            setConsulta(null);
          }}
          onSinMaterias={reiniciar}
        />
        <div className="botonera">
          <button type="submit" className="btn">
            Buscar
          </button>
        </div>
        {asignaciones.mensaje && <FinDelCaso texto={asignaciones.mensaje} onAceptar={reiniciar} />}
      </form>
      {asignaciones.cargando && <Cargando />}
      {asignaciones.lista && (
        <table className="t" style={{ minWidth: 420 }}>
          <caption className="solo-lectores">Docentes asignados a la materia</caption>
          <thead>
            <tr>
              <th scope="col" style={{ width: "75%" }}>Docente</th>
              <th scope="col" style={{ width: "25%" }}>Acción</th>
            </tr>
          </thead>
          <tbody>
            {alfabetico(asignaciones.lista, (a) => a.docente ?? "").map((a) => (
              <tr key={a.id}>
                <td>{a.docente}</td>
                <td>
                  <button type="button" className="btn danger sm" onClick={() => { setError(""); setDesactivar(a); }}>
                    Desactivar
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
      {desactivar && (
        <Confirmacion
          titulo="Desactivar asignación"
          texto={
            <>
              <strong>{desactivar.docente}</strong>
              <br />
              {MENSAJES.CONFIRMAR_DESACTIVAR_ASIGNACION}
            </>
          }
          etiquetaConfirmar="Confirmar"
          procesando={procesando}
          error={error}
          onConfirmar={confirmar}
          onCancelar={() => setDesactivar(null)}
        />
      )}
    </section>
  );
}

/** CU34 Asignar docente a materia y CU35 Desactivar asignación docente. */
export default function Asignaciones() {
  const [activas] = useLista<CarreraDTO>("/admin/carreras/activas");
  const carreras = alfabetico(activas, (c) => c.nombre);
  const [aviso, setAviso] = useState("");
  const [consulta, setConsulta] = useState<Consulta | null>(null);
  const [version, setVersion] = useState(0);

  return (
    <>
      <Aviso texto={aviso} onCerrar={() => setAviso("")} />
      <EncabezadoPanel titulo="Asignaciones docentes" bajada="Asigná docentes a las materias de cada carrera o desactivá una asignación." />
      <div className="columnas">
        <FormularioAsignacion
          carreras={carreras}
          setAviso={setAviso}
          onAsignada={(idCarrera, idMateria) => {
            // Muestra a la derecha la materia recién asignada, con la lista al día.
            setConsulta({ idCarrera, idMateria });
            setVersion((v) => v + 1);
          }}
        />
        <DesactivarAsignacion
          key={version}
          carreras={carreras}
          consulta={consulta}
          setConsulta={setConsulta}
          setAviso={setAviso}
        />
      </div>
    </>
  );
}
