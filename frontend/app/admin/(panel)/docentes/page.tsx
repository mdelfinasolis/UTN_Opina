"use client";

import { useState, type FormEvent } from "react";
import { BotonesFiltro, ChipEstado, EncabezadoPanel, OpcionesEstado, TablaPanel, useBusqueda } from "@/components/admin";
import { Aviso, Campo, CampoSelect, Confirmacion, ErrorGeneral, Modal, Paginacion } from "@/components/ui";
import { ErrorApi, mensajeDe, pedir } from "@/lib/api";
import { inactivo } from "@/lib/formato";
import { MENSAJES } from "@/lib/mensajes";
import type { DocenteDTO } from "@/lib/tipos";
import { normalizar, sinErrores, Validador, type Errores } from "@/lib/validaciones";

const SIN_FILTROS = { dni: "", texto: "", estado: "TODOS" };

/** Modal de alta (CU27) o modificación (CU28) de un docente. */
function FormularioDocente({
  docente,
  onGuardado,
  onCancelar,
}: {
  docente: DocenteDTO | null;
  onGuardado: (mensaje: string) => void;
  onCancelar: () => void;
}) {
  const [dni, setDni] = useState(docente?.dni ?? "");
  const [nombre, setNombre] = useState(docente?.nombre ?? "");
  const [apellido, setApellido] = useState(docente?.apellido ?? "");
  const [errores, setErrores] = useState<Errores>({});
  const [error, setError] = useState("");
  const [procesando, setProcesando] = useState(false);

  const guardar = async (e: FormEvent) => {
    e.preventDefault();
    const v = new Validador();
    if (!docente) v.dni("dni", dni);
    const resultado = v.nombrePersona("nombre", nombre).nombrePersona("apellido", apellido).resultado();
    setErrores(resultado);
    setError("");
    if (!sinErrores(resultado)) return;
    setProcesando(true);
    const cuerpo = { dni: dni.trim(), nombre: normalizar(nombre), apellido: normalizar(apellido), estado: null };
    try {
      if (docente) {
        await pedir(`/admin/docentes/${docente.dni}`, { metodo: "PUT", cuerpo });
        onGuardado(MENSAJES.DOCENTE_MODIFICADO);
      } else {
        await pedir("/admin/docentes", { metodo: "POST", cuerpo });
        onGuardado(MENSAJES.DOCENTE_DADO_DE_ALTA);
      }
    } catch (ex) {
      if (ex instanceof ErrorApi && ex.estado === 400) setErrores(ex.errores);
      else setError(mensajeDe(ex));
    } finally {
      setProcesando(false);
    }
  };

  return (
    <Modal titulo={docente ? "Modificar docente" : "Dar de alta docente"} onCancelar={onCancelar}>
      <form onSubmit={guardar} noValidate style={{ display: "flex", flexDirection: "column", gap: 16 }}>
        <div className="grilla-campos">
          <Campo etiqueta={docente ? "DNI (no modificable)" : "DNI"} inputMode="numeric" maxLength={8} placeholder="Sin puntos" readOnly={!!docente} value={dni} onChange={(e) => setDni(e.target.value.replace(/\D/g, ""))} error={errores.dni} />
          <Campo etiqueta="Nombre" maxLength={100} value={nombre} onChange={(e) => setNombre(e.target.value)} error={errores.nombre} />
          <Campo etiqueta="Apellido" maxLength={100} value={apellido} onChange={(e) => setApellido(e.target.value)} error={errores.apellido} />
        </div>
        <ErrorGeneral texto={error} />
        <div className="botonera">
          <button type="button" className="btn ghost" onClick={onCancelar} disabled={procesando}>
            Cancelar
          </button>
          <button type="submit" className="btn" disabled={procesando}>
            {procesando ? "Guardando…" : docente ? "Guardar cambios" : "Guardar"}
          </button>
        </div>
      </form>
    </Modal>
  );
}

/** Acción pendiente de confirmación (CU29 y CU37). */
type Pendiente = { tipo: "desactivar" | "reactivar"; docente: DocenteDTO } | null;

/** CU26 Consultar docentes, con CU27, CU28, CU29 y CU37. */
export default function Docentes() {
  const [filtros, setFiltros] = useState(SIN_FILTROS);
  const [erroresFiltro, setErroresFiltro] = useState<Errores>({});
  const busqueda = useBusqueda<DocenteDTO>("/admin/docentes", SIN_FILTROS);
  const [aviso, setAviso] = useState("");
  const [formulario, setFormulario] = useState<{ docente: DocenteDTO | null } | null>(null);
  const [pendiente, setPendiente] = useState<Pendiente>(null);
  const [procesando, setProcesando] = useState(false);
  const [errorConfirmacion, setErrorConfirmacion] = useState("");

  const confirmar = async () => {
    if (!pendiente) return;
    setProcesando(true);
    setErrorConfirmacion("");
    try {
      const { dni } = pendiente.docente;
      if (pendiente.tipo === "desactivar") {
        await pedir(`/admin/docentes/${dni}/desactivacion`, { metodo: "POST" });
        setAviso(MENSAJES.DOCENTE_DESACTIVADO);
      } else {
        await pedir(`/admin/docentes/${dni}/reactivacion`, { metodo: "POST" });
        setAviso(MENSAJES.DOCENTE_REACTIVADO);
      }
      setPendiente(null);
      busqueda.recargar();
    } catch (ex) {
      setErrorConfirmacion(mensajeDe(ex));
    } finally {
      setProcesando(false);
    }
  };

  const pagina = busqueda.pagina;
  const errores = { ...busqueda.errores, ...erroresFiltro };

  return (
    <>
      <Aviso texto={aviso} onCerrar={() => setAviso("")} />
      <EncabezadoPanel
        titulo="Docentes"
        bajada="Un docente reactivado debe volver a asignarse a las materias que dicte."
        alta="Dar de alta docente"
        onAlta={() => {
          setAviso("");
          setFormulario({ docente: null });
        }}
      />
      <form
        className="filtros"
        role="search"
        noValidate
        onSubmit={(e) => {
          e.preventDefault();
          const v = new Validador().cumple("dni", filtros.dni, (x) => /^[0-9]{8}$/.test(x), MENSAJES.FORMATO_DNI).resultado();
          setErroresFiltro(v);
          if (sinErrores(v)) {
            setAviso("");
            busqueda.buscar({ ...filtros, texto: filtros.texto.trim() });
          }
        }}
      >
        <Campo etiqueta="DNI" inputMode="numeric" maxLength={8} placeholder="Sin puntos" value={filtros.dni} onChange={(e) => setFiltros({ ...filtros, dni: e.target.value.replace(/\D/g, "") })} error={errores.dni} estilo={{ flex: "1 1 140px" }} />
        <Campo etiqueta="Apellido" maxLength={100} value={filtros.texto} onChange={(e) => setFiltros({ ...filtros, texto: e.target.value })} error={errores.texto} estilo={{ flex: "2 1 200px" }} />
        <CampoSelect etiqueta="Estado" value={filtros.estado} onChange={(e) => setFiltros({ ...filtros, estado: e.target.value })} estilo={{ flex: "1 1 130px" }}>
          <OpcionesEstado />
        </CampoSelect>
        <BotonesFiltro
          buscando={busqueda.buscando}
          onLimpiar={() => {
            setFiltros(SIN_FILTROS);
            setErroresFiltro({});
            busqueda.buscar(SIN_FILTROS);
          }}
        />
      </form>
      <ErrorGeneral texto={busqueda.error} />
      {pagina && (
        <TablaPanel
          minimo={640}
          vacia={pagina.elementos.length === 0}
          mensajeVacio={MENSAJES.SIN_DOCENTES}
          pie={<Paginacion pagina={pagina.pagina} totalPaginas={pagina.totalPaginas} totalElementos={pagina.totalElementos} tamanio={pagina.tamanio} cantidad={pagina.elementos.length} onIr={busqueda.irAPagina} />}
        >
          <thead>
            <tr>
              <th scope="col" style={{ width: "18%" }}>DNI</th>
              <th scope="col" style={{ width: "40%" }}>Apellido y nombre</th>
              <th scope="col" style={{ width: "15%" }}>Estado</th>
              <th scope="col" style={{ width: "27%" }}>Acciones</th>
            </tr>
          </thead>
          <tbody>
            {pagina.elementos.map((d) => (
              <tr key={d.dni}>
                <td>{d.dni}</td>
                <td style={{ fontWeight: 600 }}>
                  {d.apellido}, {d.nombre}
                </td>
                <td>
                  <ChipEstado estado={d.estado} />
                </td>
                <td>
                  <div className="acciones">
                    {inactivo(d.estado) ? (
                      <button type="button" className="btn sm" onClick={() => setPendiente({ tipo: "reactivar", docente: d })}>
                        Reactivar
                      </button>
                    ) : (
                      <>
                        <button
                          type="button"
                          className="btn ghost sm"
                          onClick={() => {
                            setAviso("");
                            setFormulario({ docente: d });
                          }}
                        >
                          Modificar
                        </button>
                        <button type="button" className="btn danger sm" onClick={() => setPendiente({ tipo: "desactivar", docente: d })}>
                          Desactivar
                        </button>
                      </>
                    )}
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </TablaPanel>
      )}

      {formulario && (
        <FormularioDocente
          docente={formulario.docente}
          onGuardado={(mensaje) => {
            setFormulario(null);
            setAviso(mensaje);
            busqueda.recargar();
          }}
          onCancelar={() => {
            setAviso(formulario.docente ? MENSAJES.MODIFICACION_DOCENTE_CANCELADA : MENSAJES.ALTA_DOCENTE_CANCELADA);
            setFormulario(null);
          }}
        />
      )}

      {pendiente && (
        <Confirmacion
          titulo={pendiente.tipo === "desactivar" ? "Desactivar docente" : "Reactivar docente"}
          texto={
            <>
              <strong>
                {pendiente.docente.apellido}, {pendiente.docente.nombre}
              </strong>
              <br />
              {pendiente.tipo === "desactivar" ? MENSAJES.CONFIRMAR_DESACTIVAR_DOCENTE : MENSAJES.CONFIRMAR_REACTIVAR_DOCENTE}
            </>
          }
          procesando={procesando}
          error={errorConfirmacion}
          onConfirmar={confirmar}
          onCancelar={() => {
            setPendiente(null);
            setErrorConfirmacion("");
          }}
        />
      )}
    </>
  );
}
