"use client";

import { useState, type FormEvent } from "react";
import { BotonesFiltro, ChipEstado, EncabezadoPanel, OpcionesEstado, TablaPanel, useBusqueda, useLista } from "@/components/admin";
import { Aviso, Campo, CampoArea, CampoSelect, Confirmacion, ErrorGeneral, Modal, Paginacion } from "@/components/ui";
import { ErrorApi, mensajeDe, pedir } from "@/lib/api";
import { alfabetico, inactivo } from "@/lib/formato";
import { MENSAJES } from "@/lib/mensajes";
import type { CarreraDTO, MateriaDTO } from "@/lib/tipos";
import { normalizar, sinErrores, Validador, type Errores } from "@/lib/validaciones";

const SIN_FILTROS = { texto: "", idCarrera: "", estado: "TODOS" };

/** Modal de alta (CU23) o modificación (CU24) de una materia. */
function FormularioMateria({
  materia,
  onGuardado,
  onCancelar,
}: {
  materia: MateriaDTO | null;
  onGuardado: (mensaje: string) => void;
  onCancelar: () => void;
}) {
  const [nombre, setNombre] = useState(materia?.nombre ?? "");
  const [descripcion, setDescripcion] = useState(materia?.descripcion ?? "");
  const [errores, setErrores] = useState<Errores>({});
  const [error, setError] = useState("");
  const [procesando, setProcesando] = useState(false);

  const guardar = async (e: FormEvent) => {
    e.preventDefault();
    const v = new Validador()
      .texto("nombre", nombre, 150, MENSAJES.MAXIMO_150)
      .textoOpcional("descripcion", descripcion, 500, MENSAJES.MAXIMO_500)
      .resultado();
    setErrores(v);
    setError("");
    if (!sinErrores(v)) return;
    setProcesando(true);
    const cuerpo = {
      id: materia?.id ?? null,
      nombre: normalizar(nombre),
      descripcion: descripcion.trim() === "" ? null : descripcion.trim(),
      carreras: [],
      estado: null,
    };
    try {
      if (materia) {
        await pedir(`/admin/materias/${materia.id}`, { metodo: "PUT", cuerpo });
        onGuardado(MENSAJES.MATERIA_MODIFICADA);
      } else {
        await pedir("/admin/materias", { metodo: "POST", cuerpo });
        onGuardado(MENSAJES.MATERIA_DADA_DE_ALTA);
      }
    } catch (ex) {
      if (ex instanceof ErrorApi && ex.estado === 400) setErrores(ex.errores);
      else setError(mensajeDe(ex));
    } finally {
      setProcesando(false);
    }
  };

  return (
    <Modal titulo={materia ? "Modificar materia" : "Dar de alta materia"} onCancelar={onCancelar}>
      <form onSubmit={guardar} noValidate style={{ display: "flex", flexDirection: "column", gap: 16 }}>
        <Campo etiqueta="Nombre" maxLength={150} placeholder="Nombre de la materia" value={nombre} onChange={(e) => setNombre(e.target.value)} error={errores.nombre} />
        <CampoArea etiqueta="Descripción" maxLength={500} placeholder="Opcional, hasta 500 caracteres" value={descripcion} onChange={(e) => setDescripcion(e.target.value)} error={errores.descripcion} />
        <span className="ayuda" style={{ marginTop: -10, textAlign: "right" }}>
          {descripcion.length} / 500
        </span>
        <ErrorGeneral texto={error} />
        <div className="botonera">
          <button type="button" className="btn ghost" onClick={onCancelar} disabled={procesando}>
            Cancelar
          </button>
          <button type="submit" className="btn" disabled={procesando}>
            {procesando ? "Guardando…" : materia ? "Guardar cambios" : "Guardar"}
          </button>
        </div>
      </form>
    </Modal>
  );
}

/** CU22 Consultar materias registradas, con CU23, CU24 y CU25. */
export default function Materias() {
  const [filtros, setFiltros] = useState(SIN_FILTROS);
  const busqueda = useBusqueda<MateriaDTO>("/admin/materias", SIN_FILTROS);
  const [carreras] = useLista<CarreraDTO>("/admin/carreras/todas");
  const [aviso, setAviso] = useState("");
  const [formulario, setFormulario] = useState<{ materia: MateriaDTO | null } | null>(null);
  const [desactivar, setDesactivar] = useState<MateriaDTO | null>(null);
  const [procesando, setProcesando] = useState(false);
  const [errorConfirmacion, setErrorConfirmacion] = useState("");

  const confirmar = async () => {
    if (!desactivar) return;
    setProcesando(true);
    setErrorConfirmacion("");
    try {
      await pedir(`/admin/materias/${desactivar.id}/desactivacion`, { metodo: "POST" });
      setDesactivar(null);
      setAviso(MENSAJES.MATERIA_DESACTIVADA);
      busqueda.recargar();
    } catch (ex) {
      setErrorConfirmacion(mensajeDe(ex));
    } finally {
      setProcesando(false);
    }
  };

  const pagina = busqueda.pagina;

  return (
    <>
      <Aviso texto={aviso} onCerrar={() => setAviso("")} />
      <EncabezadoPanel
        titulo="Materias"
        bajada="Una misma materia puede asociarse a varias carreras."
        alta="Dar de alta materia"
        onAlta={() => {
          setAviso("");
          setFormulario({ materia: null });
        }}
      />
      <form
        className="filtros"
        role="search"
        noValidate
        onSubmit={(e) => {
          e.preventDefault();
          setAviso("");
          busqueda.buscar({ ...filtros, texto: filtros.texto.trim() });
        }}
      >
        <Campo etiqueta="Nombre" maxLength={150} value={filtros.texto} onChange={(e) => setFiltros({ ...filtros, texto: e.target.value })} error={busqueda.errores.texto} estilo={{ flex: "2 1 200px" }} />
        <CampoSelect etiqueta="Carrera" value={filtros.idCarrera} onChange={(e) => setFiltros({ ...filtros, idCarrera: e.target.value })} estilo={{ flex: "2 1 220px" }}>
          <option value="">Todas</option>
          {alfabetico(carreras, (c) => c.nombre).map((c) => (
            <option key={c.id} value={c.id}>
              {c.nombre}
              {inactivo(c.estado) ? " (Inactiva)" : ""}
            </option>
          ))}
        </CampoSelect>
        <CampoSelect etiqueta="Estado" value={filtros.estado} onChange={(e) => setFiltros({ ...filtros, estado: e.target.value })} estilo={{ flex: "1 1 130px" }}>
          <OpcionesEstado femenino />
        </CampoSelect>
        <BotonesFiltro
          buscando={busqueda.buscando}
          onLimpiar={() => {
            setFiltros(SIN_FILTROS);
            busqueda.buscar(SIN_FILTROS);
          }}
        />
      </form>
      <ErrorGeneral texto={busqueda.error} />
      {pagina && (
        <TablaPanel
          minimo={760}
          vacia={pagina.elementos.length === 0}
          mensajeVacio={MENSAJES.SIN_MATERIAS}
          pie={<Paginacion pagina={pagina.pagina} totalPaginas={pagina.totalPaginas} totalElementos={pagina.totalElementos} tamanio={pagina.tamanio} cantidad={pagina.elementos.length} onIr={busqueda.irAPagina} />}
        >
          <thead>
            <tr>
              <th scope="col" style={{ width: "30%" }}>Nombre</th>
              <th scope="col" style={{ width: "35%" }}>Carreras asociadas</th>
              <th scope="col" style={{ width: "12%" }}>Estado</th>
              <th scope="col" style={{ width: "23%" }}>Acciones</th>
            </tr>
          </thead>
          <tbody>
            {pagina.elementos.map((m) => (
              <tr key={m.id}>
                <td style={{ fontWeight: 600 }}>{m.nombre}</td>
                <td>{(m.carreras ?? []).length ? (m.carreras ?? []).join(" · ") : <span style={{ color: "var(--texto-tenue)" }}>Sin carreras asociadas</span>}</td>
                <td>
                  <ChipEstado estado={m.estado} femenino />
                </td>
                <td>
                  {!inactivo(m.estado) && (
                    <div className="acciones">
                      <button
                        type="button"
                        className="btn ghost sm"
                        onClick={() => {
                          setAviso("");
                          setFormulario({ materia: m });
                        }}
                      >
                        Modificar
                      </button>
                      <button type="button" className="btn danger sm" onClick={() => setDesactivar(m)}>
                        Desactivar
                      </button>
                    </div>
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </TablaPanel>
      )}

      {formulario && (
        <FormularioMateria
          materia={formulario.materia}
          onGuardado={(mensaje) => {
            setFormulario(null);
            setAviso(mensaje);
            busqueda.recargar();
          }}
          onCancelar={() => {
            setAviso(formulario.materia ? MENSAJES.MODIFICACION_MATERIA_CANCELADA : MENSAJES.ALTA_MATERIA_CANCELADA);
            setFormulario(null);
          }}
        />
      )}

      {desactivar && (
        <Confirmacion
          titulo="Desactivar materia"
          texto={
            <>
              <strong>{desactivar.nombre}</strong>
              <br />
              {MENSAJES.CONFIRMAR_DESACTIVAR_MATERIA}
            </>
          }
          procesando={procesando}
          error={errorConfirmacion}
          onConfirmar={confirmar}
          onCancelar={() => {
            setDesactivar(null);
            setErrorConfirmacion("");
          }}
        />
      )}
    </>
  );
}
