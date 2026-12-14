"use client";

import { useRef, useState, type FormEvent } from "react";
import { EncabezadoPanel } from "@/components/admin";
import { Aviso, CampoSelect, ErrorGeneral } from "@/components/ui";
import { ErrorApi, mensajeDe, pedir } from "@/lib/api";
import { MENSAJES } from "@/lib/mensajes";
import type { ResultadoImportacionDTO, TipoImportacion } from "@/lib/tipos";
import { sinErrores, Validador, type Errores } from "@/lib/validaciones";

/** Tamaño máximo del archivo: 5 MB (CU36, paso 2). */
const TAMANIO_MAXIMO = 5 * 1024 * 1024;

/** Opciones de "Tipo de datos" con sus columnas requeridas (observaciones de CU36 y decisión 24). */
const TIPOS: { valor: TipoImportacion; etiqueta: string; columnas: string; nota?: string }[] = [
  {
    valor: "ALUMNOS",
    etiqueta: "Alumnos",
    columnas: "legajo, dni, nombre, apellido, correo_institucional, carreras",
    nota: "Las carreras van por nombre, separadas por una barra vertical |.",
  },
  { valor: "CARRERAS", etiqueta: "Carreras", columnas: "nombre" },
  { valor: "MATERIAS", etiqueta: "Materias", columnas: "nombre, descripcion", nota: "La descripción puede quedar vacía." },
  { valor: "DOCENTES", etiqueta: "Docentes", columnas: "dni, nombre, apellido" },
  {
    valor: "ASOCIACIONES",
    etiqueta: "Asociaciones carrera-materia",
    columnas: "carrera, materia, anio_plan",
    nota: "Carrera y materia van por nombre; el año, de 1 a 5.",
  },
  { valor: "MATERIAS_EN_CURSO", etiqueta: "Materias en curso", columnas: "legajo_alumno, carrera, materia" },
  { valor: "ASIGNACIONES", etiqueta: "Asignaciones docentes", columnas: "dni_docente, carrera, materia" },
];

/** Si el archivo es .csv o .xlsx y no supera los 5 MB. */
function archivoAdmitido(archivo: File): boolean {
  return /\.(csv|xlsx)$/i.test(archivo.name) && archivo.size > 0 && archivo.size <= TAMANIO_MAXIMO;
}

/** Paso 8 de CU36: filas registradas, filas rechazadas y el motivo de cada rechazo. */
function Resumen({ resultado, tipo, onAceptar }: { resultado: ResultadoImportacionDTO; tipo: string; onAceptar: () => void }) {
  const rechazadas = resultado.filasRechazadas;
  return (
    <section className="formulario-caja" aria-labelledby="titulo-resumen" style={{ maxWidth: 760 }}>
      <h2 id="titulo-resumen">Resumen de la importación · {tipo}</h2>
      <div className="dos-columnas">
        <div className="tarjeta" role="status">
          <div className="volanta">Filas registradas</div>
          <strong style={{ fontSize: 32, color: "var(--azul)" }}>{resultado.filasRegistradas}</strong>
        </div>
        <div className="tarjeta">
          <div className="volanta">Filas rechazadas</div>
          <strong style={{ fontSize: 32, color: rechazadas.length ? "var(--error)" : undefined }}>{rechazadas.length}</strong>
        </div>
      </div>
      {rechazadas.length > 0 && (
        <div className="tabla-caja">
          <table className="t" style={{ minWidth: 420 }}>
            <caption className="solo-lectores">Filas rechazadas</caption>
            <thead>
              <tr>
                <th scope="col" style={{ width: "18%" }}>Fila</th>
                <th scope="col">Motivo del rechazo</th>
              </tr>
            </thead>
            <tbody>
              {rechazadas.map((f) => (
                <tr key={f.numeroFila}>
                  <td>{f.numeroFila}</td>
                  <td>{f.motivo}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      <div className="botonera">
        <button type="button" className="btn" onClick={onAceptar} autoFocus>
          Aceptar
        </button>
      </div>
    </section>
  );
}

/** CU36 Importar datos desde archivo. */
export default function Importar() {
  const [tipo, setTipo] = useState<TipoImportacion | "">("");
  const [archivo, setArchivo] = useState<File | null>(null);
  const entrada = useRef<HTMLInputElement>(null);
  const [errores, setErrores] = useState<Errores>({});
  const [error, setError] = useState("");
  const [aviso, setAviso] = useState("");
  const [procesando, setProcesando] = useState(false);
  const [resultado, setResultado] = useState<ResultadoImportacionDTO | null>(null);
  const elegido = TIPOS.find((t) => t.valor === tipo);

  const limpiar = () => {
    setTipo("");
    setArchivo(null);
    if (entrada.current) entrada.current.value = "";
    setErrores({});
    setError("");
  };

  const importar = async (e: FormEvent) => {
    e.preventDefault();
    const v = new Validador()
      .obligatorio("tipo", tipo)
      .obligatorio("archivo", archivo?.name ?? "")
      .resultado();
    if (!v.archivo && archivo && !archivoAdmitido(archivo)) {
      v.archivo = MENSAJES.FORMATO_ARCHIVO;
    }
    setErrores(v);
    setError("");
    setAviso("");
    if (!sinErrores(v) || !archivo) return;
    const formulario = new FormData();
    formulario.append("tipo", tipo);
    formulario.append("archivo", archivo);
    setProcesando(true);
    try {
      setResultado(await pedir<ResultadoImportacionDTO>("/admin/importaciones", { metodo: "POST", formulario }));
    } catch (ex) {
      setError(mensajeDe(ex));
      if (ex instanceof ErrorApi && ex.estado === 400) setErrores(ex.errores);
    } finally {
      setProcesando(false);
    }
  };

  if (resultado) {
    return (
      <>
        <EncabezadoPanel titulo="Importar datos" bajada="Cargá en forma masiva datos desde un archivo CSV o Excel." />
        <Resumen
          resultado={resultado}
          tipo={elegido?.etiqueta ?? ""}
          onAceptar={() => {
            setResultado(null);
            limpiar();
          }}
        />
      </>
    );
  }

  return (
    <>
      <Aviso texto={aviso} onCerrar={() => setAviso("")} />
      <EncabezadoPanel titulo="Importar datos" bajada="Cargá en forma masiva datos desde un archivo CSV o Excel." />
      <div className="columnas">
        <form className="formulario-caja angosta" onSubmit={importar} noValidate aria-busy={procesando}>
          <h2>Archivo a importar</h2>
          <CampoSelect etiqueta="Tipo de datos" value={tipo} onChange={(e) => setTipo(e.target.value as TipoImportacion | "")} error={errores.tipo}>
            <option value="">Seleccioná un tipo de datos</option>
            {TIPOS.map((t) => (
              <option key={t.valor} value={t.valor}>
                {t.etiqueta}
              </option>
            ))}
          </CampoSelect>
          <label className="lab">
            Archivo
            <input
              ref={entrada}
              type="file"
              className="in"
              accept=".csv,.xlsx,text/csv,application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
              aria-invalid={errores.archivo ? true : undefined}
              aria-describedby="archivo-ayuda"
              onChange={(e) => setArchivo(e.target.files?.[0] ?? null)}
            />
            <span id="archivo-ayuda" className={errores.archivo ? "error-campo" : "ayuda"}>
              {errores.archivo || "CSV (.csv) o Excel (.xlsx) de hasta 5 MB. La primera fila lleva los nombres de las columnas."}
            </span>
          </label>
          {elegido && (
            <div className="info">
              <strong>Columnas requeridas:</strong> {elegido.columnas}
              {elegido.nota && <> · {elegido.nota}</>}
            </div>
          )}
          <ErrorGeneral texto={error} />
          <div className="botonera">
            <button
              type="button"
              className="btn ghost"
              disabled={procesando}
              onClick={() => {
                limpiar();
                setAviso(MENSAJES.IMPORTACION_CANCELADA);
              }}
            >
              Cancelar
            </button>
            <button type="submit" className="btn" disabled={procesando}>
              {procesando ? "Importando…" : "Importar"}
            </button>
          </div>
        </form>

        <section className="tabla-caja ancha" aria-labelledby="titulo-columnas">
          <h2 id="titulo-columnas" className="tabla-titulo">
            Columnas por tipo de datos
          </h2>
          <table className="t" style={{ minWidth: 460 }}>
            <thead>
              <tr>
                <th scope="col" style={{ width: "34%" }}>Tipo de datos</th>
                <th scope="col">Columnas</th>
              </tr>
            </thead>
            <tbody>
              {TIPOS.map((t) => (
                <tr key={t.valor} aria-current={t.valor === tipo ? "true" : undefined} style={t.valor === tipo ? { background: "var(--fondo)" } : undefined}>
                  <td>{t.etiqueta}</td>
                  <td>
                    <code>{t.columnas}</code>
                    {t.nota && <div className="ayuda">{t.nota}</div>}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </section>
      </div>
    </>
  );
}
