"use client";

import { useState, type FormEvent } from "react";
import { BotonesFiltro, ChipEstado, EncabezadoPanel, OpcionesEstado, TablaPanel, useBusqueda } from "@/components/admin";
import { Aviso, Campo, CampoSelect, Confirmacion, ErrorGeneral, Modal, Paginacion } from "@/components/ui";
import { ErrorApi, mensajeDe, pedir } from "@/lib/api";
import { inactivo } from "@/lib/formato";
import { MENSAJES } from "@/lib/mensajes";
import type { CarreraDTO } from "@/lib/tipos";
import { normalizar, sinErrores, Validador, type Errores } from "@/lib/validaciones";

const SIN_FILTROS = { texto: "", estado: "TODOS" };

/** Modal de alta (CU19) o modificación (CU20) de una carrera. */
function FormularioCarrera({
  carrera,
  onGuardado,
  onCancelar,
}: {
  carrera: CarreraDTO | null;
  onGuardado: (mensaje: string) => void;
  onCancelar: () => void;
}) {
  const [nombre, setNombre] = useState(carrera?.nombre ?? "");
  const [errores, setErrores] = useState<Errores>({});
  const [error, setError] = useState("");
  const [procesando, setProcesando] = useState(false);

  const guardar = async (e: FormEvent) => {
    e.preventDefault();
    const v = new Validador().texto("nombre", nombre, 150, MENSAJES.MAXIMO_150).resultado();
    setErrores(v);
    setError("");
    if (!sinErrores(v)) return;
    setProcesando(true);
    const cuerpo = { id: carrera?.id ?? null, nombre: normalizar(nombre), estado: null };
    try {
      if (carrera) {
        await pedir(`/admin/carreras/${carrera.id}`, { metodo: "PUT", cuerpo });
        onGuardado(MENSAJES.CARRERA_MODIFICADA);
      } else {
        await pedir("/admin/carreras", { metodo: "POST", cuerpo });
        onGuardado(MENSAJES.CARRERA_DADA_DE_ALTA);
      }
    } catch (ex) {
      if (ex instanceof ErrorApi && ex.estado === 400) setErrores(ex.errores);
      else setError(mensajeDe(ex));
    } finally {
      setProcesando(false);
    }
  };

  return (
    <Modal titulo={carrera ? "Modificar carrera" : "Dar de alta carrera"} onCancelar={onCancelar}>
      <form onSubmit={guardar} noValidate style={{ display: "flex", flexDirection: "column", gap: 16 }}>
        <Campo etiqueta="Nombre" maxLength={150} placeholder="Nombre de la carrera" value={nombre} onChange={(e) => setNombre(e.target.value)} error={errores.nombre} />
        <ErrorGeneral texto={error} />
        <div className="botonera">
          <button type="button" className="btn ghost" onClick={onCancelar} disabled={procesando}>
            Cancelar
          </button>
          <button type="submit" className="btn" disabled={procesando}>
            {procesando ? "Guardando…" : carrera ? "Guardar cambios" : "Guardar"}
          </button>
        </div>
      </form>
    </Modal>
  );
}

/** CU18 Consultar carreras, con CU19, CU20 y CU21. Las carreras inactivas no se reactivan ni se modifican. */
export default function Carreras() {
  const [filtros, setFiltros] = useState(SIN_FILTROS);
  const busqueda = useBusqueda<CarreraDTO>("/admin/carreras", SIN_FILTROS);
  const [aviso, setAviso] = useState("");
  const [formulario, setFormulario] = useState<{ carrera: CarreraDTO | null } | null>(null);
  const [desactivar, setDesactivar] = useState<CarreraDTO | null>(null);
  const [procesando, setProcesando] = useState(false);
  const [errorConfirmacion, setErrorConfirmacion] = useState("");

  const confirmar = async () => {
    if (!desactivar) return;
    setProcesando(true);
    setErrorConfirmacion("");
    try {
      await pedir(`/admin/carreras/${desactivar.id}/desactivacion`, { metodo: "POST" });
      setDesactivar(null);
      setAviso(MENSAJES.CARRERA_DESACTIVADA);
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
        titulo="Carreras"
        bajada="Las carreras desactivadas no se reactivan: si vuelven a dictarse, se registran como nuevas."
        alta="Dar de alta carrera"
        onAlta={() => {
          setAviso("");
          setFormulario({ carrera: null });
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
        <Campo etiqueta="Nombre" maxLength={150} value={filtros.texto} onChange={(e) => setFiltros({ ...filtros, texto: e.target.value })} error={busqueda.errores.texto} estilo={{ flex: "3 1 240px" }} />
        <CampoSelect etiqueta="Estado" value={filtros.estado} onChange={(e) => setFiltros({ ...filtros, estado: e.target.value })} estilo={{ flex: "1 1 140px" }}>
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
          minimo={640}
          vacia={pagina.elementos.length === 0}
          mensajeVacio={MENSAJES.SIN_CARRERAS}
          pie={<Paginacion pagina={pagina.pagina} totalPaginas={pagina.totalPaginas} totalElementos={pagina.totalElementos} tamanio={pagina.tamanio} cantidad={pagina.elementos.length} onIr={busqueda.irAPagina} />}
        >
          <thead>
            <tr>
              <th scope="col" style={{ width: "60%" }}>Nombre</th>
              <th scope="col" style={{ width: "15%" }}>Estado</th>
              <th scope="col" style={{ width: "25%" }}>Acciones</th>
            </tr>
          </thead>
          <tbody>
            {pagina.elementos.map((c) => (
              <tr key={c.id}>
                <td style={{ fontWeight: 600 }}>{c.nombre}</td>
                <td>
                  <ChipEstado estado={c.estado} femenino />
                </td>
                <td>
                  {!inactivo(c.estado) && (
                    <div className="acciones">
                      <button
                        type="button"
                        className="btn ghost sm"
                        onClick={() => {
                          setAviso("");
                          setFormulario({ carrera: c });
                        }}
                      >
                        Modificar
                      </button>
                      <button type="button" className="btn danger sm" onClick={() => setDesactivar(c)}>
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
        <FormularioCarrera
          carrera={formulario.carrera}
          onGuardado={(mensaje) => {
            setFormulario(null);
            setAviso(mensaje);
            busqueda.recargar();
          }}
          onCancelar={() => {
            setAviso(formulario.carrera ? MENSAJES.MODIFICACION_CARRERA_CANCELADA : MENSAJES.ALTA_CARRERA_CANCELADA);
            setFormulario(null);
          }}
        />
      )}

      {desactivar && (
        <Confirmacion
          titulo="Desactivar carrera"
          texto={
            <>
              <strong>{desactivar.nombre}</strong>
              <br />
              {MENSAJES.CONFIRMAR_DESACTIVAR_CARRERA}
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
