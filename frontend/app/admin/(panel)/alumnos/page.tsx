"use client";

import { useState, type FormEvent } from "react";
import { BotonesFiltro, ChipEstado, EncabezadoPanel, OpcionesEstado, TablaPanel, useBusqueda, useLista } from "@/components/admin";
import { Aviso, Campo, CampoSelect, Confirmacion, ErrorGeneral, Modal, Paginacion } from "@/components/ui";
import { ErrorApi, mensajeDe, pedir } from "@/lib/api";
import { alfabetico, inactivo } from "@/lib/formato";
import { MENSAJES } from "@/lib/mensajes";
import type { AlumnoDTO, CarreraDTO } from "@/lib/tipos";
import { normalizar, sinErrores, Validador, type Errores } from "@/lib/validaciones";

/** Filtros de CU14 (Estado: "Todos" por defecto). */
const SIN_FILTROS = { legajo: "", dni: "", apellido: "", idCarrera: "", estado: "TODOS" };

/** Modal de alta (CU15) o modificación (CU16). */
function FormularioAlumno({
  alumno,
  carreras,
  onGuardado,
  onCancelar,
}: {
  alumno: AlumnoDTO | null;
  carreras: CarreraDTO[];
  onGuardado: (mensaje: string) => void;
  onCancelar: () => void;
}) {
  const edicion = alumno !== null;
  const activas = alfabetico(carreras.filter((c) => !inactivo(c.estado)), (c) => c.nombre);
  const inactivasDelAlumno = carreras.filter((c) => inactivo(c.estado) && alumno?.idsCarreras.includes(c.id));
  const [legajo, setLegajo] = useState(alumno ? String(alumno.legajo) : "");
  const [dni, setDni] = useState(alumno?.dni ?? "");
  const [nombre, setNombre] = useState(alumno?.nombre ?? "");
  const [apellido, setApellido] = useState(alumno?.apellido ?? "");
  const [correo, setCorreo] = useState(alumno?.correoInstitucional ?? "");
  const [ids, setIds] = useState<number[]>(alumno ? alumno.idsCarreras.filter((id) => activas.some((c) => c.id === id)) : []);
  const [errores, setErrores] = useState<Errores>({});
  const [error, setError] = useState("");
  const [procesando, setProcesando] = useState(false);

  const alternar = (id: number) => setIds((actual) => (actual.includes(id) ? actual.filter((x) => x !== id) : [...actual, id]));

  const guardar = async (e: FormEvent) => {
    e.preventDefault();
    const v = new Validador();
    if (!edicion) {
      v.legajo("legajo", legajo).dni("dni", dni);
    }
    const resultado = v
      .nombrePersona("nombre", nombre)
      .nombrePersona("apellido", apellido)
      .correo("correoInstitucional", correo)
      .obligatorio("idsCarreras", ids)
      .resultado();
    setErrores(resultado);
    setError("");
    if (!sinErrores(resultado)) {
      return;
    }
    setProcesando(true);
    const cuerpo: AlumnoDTO = {
      legajo: Number(legajo),
      dni: dni.trim(),
      nombre: normalizar(nombre),
      apellido: normalizar(apellido),
      correoInstitucional: correo.trim(),
      // Las carreras inactivas del alumno se conservan (CU16, paso 2).
      idsCarreras: [...ids, ...inactivasDelAlumno.map((c) => c.id)],
      carreras: null,
      estado: null,
    };
    try {
      if (edicion) {
        await pedir(`/admin/alumnos/${alumno.legajo}`, { metodo: "PUT", cuerpo });
        onGuardado(MENSAJES.ALUMNO_MODIFICADO);
      } else {
        await pedir("/admin/alumnos", { metodo: "POST", cuerpo });
        onGuardado(MENSAJES.ALUMNO_DADO_DE_ALTA);
      }
    } catch (ex) {
      if (ex instanceof ErrorApi && ex.estado === 400) {
        setErrores(ex.errores);
      } else {
        setError(mensajeDe(ex));
      }
    } finally {
      setProcesando(false);
    }
  };

  return (
    <Modal titulo={edicion ? "Modificar alumno" : "Dar de alta alumno"} onCancelar={onCancelar} ancho={600}>
      <form onSubmit={guardar} noValidate style={{ display: "flex", flexDirection: "column", gap: 16 }}>
        <div className="grilla-campos">
          <Campo etiqueta={edicion ? "Legajo (no modificable)" : "Legajo"} inputMode="numeric" maxLength={5} placeholder="Ej.: 24817" readOnly={edicion} value={legajo} onChange={(e) => setLegajo(e.target.value.replace(/\D/g, ""))} error={errores.legajo} />
          <Campo etiqueta={edicion ? "DNI (no modificable)" : "DNI"} inputMode="numeric" maxLength={8} placeholder="Sin puntos" readOnly={edicion} value={dni} onChange={(e) => setDni(e.target.value.replace(/\D/g, ""))} error={errores.dni} />
          <Campo etiqueta="Nombre" maxLength={100} value={nombre} onChange={(e) => setNombre(e.target.value)} error={errores.nombre} />
          <Campo etiqueta="Apellido" maxLength={100} value={apellido} onChange={(e) => setApellido(e.target.value)} error={errores.apellido} />
        </div>
        <Campo etiqueta="Correo institucional" type="email" maxLength={100} placeholder="usuario@frsf.utn.edu.ar" value={correo} onChange={(e) => setCorreo(e.target.value)} error={errores.correoInstitucional} />
        <fieldset className="grupo" aria-invalid={errores.idsCarreras ? true : undefined}>
          <legend>Carreras</legend>
          {activas.map((c) => (
            <label key={c.id} className="casilla">
              <input type="checkbox" checked={ids.includes(c.id)} onChange={() => alternar(c.id)} /> {c.nombre}
            </label>
          ))}
          {activas.length === 0 && <span className="ayuda">No hay carreras activas.</span>}
          {errores.idsCarreras && <span className="error-campo">{errores.idsCarreras}</span>}
        </fieldset>
        {inactivasDelAlumno.length > 0 && (
          <div className="lab">
            Carreras inactivas (no modificables)
            <span style={{ font: "400 14px var(--font-texto)", color: "var(--texto-suave)" }}>
              {inactivasDelAlumno.map((c) => c.nombre).join(" · ")}
            </span>
          </div>
        )}
        <ErrorGeneral texto={error} />
        <div className="botonera">
          <button type="button" className="btn ghost" onClick={onCancelar} disabled={procesando}>
            Cancelar
          </button>
          <button type="submit" className="btn" disabled={procesando}>
            {procesando ? "Guardando…" : edicion ? "Guardar cambios" : "Guardar"}
          </button>
        </div>
      </form>
    </Modal>
  );
}

/** Acción pendiente de confirmación (CU17 y CU38). */
type Pendiente = { tipo: "desactivar" | "reactivar"; alumno: AlumnoDTO } | null;

/** CU14 Consultar alumnos, con CU15, CU16, CU17 y CU38. */
export default function Alumnos() {
  const [filtros, setFiltros] = useState(SIN_FILTROS);
  const busqueda = useBusqueda<AlumnoDTO>("/admin/alumnos", SIN_FILTROS);
  const [todas, recargarCarreras] = useLista<CarreraDTO>("/admin/carreras/todas");
  const [aviso, setAviso] = useState("");
  const [formulario, setFormulario] = useState<{ alumno: AlumnoDTO | null } | null>(null);
  const [pendiente, setPendiente] = useState<Pendiente>(null);
  const [procesando, setProcesando] = useState(false);
  const [errorConfirmacion, setErrorConfirmacion] = useState("");
  const [erroresFiltro, setErroresFiltro] = useState<Errores>({});

  const buscar = (e: FormEvent) => {
    e.preventDefault();
    const v = new Validador()
      .cumple("legajo", filtros.legajo, (x) => /^[0-9]{1,5}$/.test(x) && Number(x) >= 1, MENSAJES.FORMATO_LEGAJO)
      .cumple("dni", filtros.dni, (x) => /^[0-9]{8}$/.test(x), MENSAJES.FORMATO_DNI)
      .resultado();
    setErroresFiltro(v);
    if (sinErrores(v)) {
      setAviso("");
      busqueda.buscar({ ...filtros, apellido: filtros.apellido.trim() });
    }
  };

  const limpiar = () => {
    setFiltros(SIN_FILTROS);
    setErroresFiltro({});
    busqueda.buscar(SIN_FILTROS);
  };

  const confirmar = async () => {
    if (!pendiente) return;
    setProcesando(true);
    setErrorConfirmacion("");
    try {
      const { legajo } = pendiente.alumno;
      if (pendiente.tipo === "desactivar") {
        await pedir(`/admin/alumnos/${legajo}/desactivacion`, { metodo: "POST" });
        setAviso(MENSAJES.ALUMNO_DESACTIVADO);
      } else {
        await pedir(`/admin/alumnos/${legajo}/reactivacion`, { metodo: "POST" });
        setAviso(MENSAJES.ALUMNO_REACTIVADO);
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
        titulo="Alumnos"
        bajada="Consultá, modificá, desactivá o reactivá a los alumnos registrados."
        alta="Dar de alta alumno"
        onAlta={() => {
          setAviso("");
          recargarCarreras();
          setFormulario({ alumno: null });
        }}
      />
      <form className="filtros" onSubmit={buscar} noValidate role="search">
        <Campo etiqueta="Legajo" inputMode="numeric" maxLength={5} placeholder="Ej.: 24817" value={filtros.legajo} onChange={(e) => setFiltros({ ...filtros, legajo: e.target.value.replace(/\D/g, "") })} error={errores.legajo} estilo={{ flex: "1 1 120px" }} />
        <Campo etiqueta="DNI" inputMode="numeric" maxLength={8} placeholder="Sin puntos" value={filtros.dni} onChange={(e) => setFiltros({ ...filtros, dni: e.target.value.replace(/\D/g, "") })} error={errores.dni} estilo={{ flex: "1 1 140px" }} />
        <Campo etiqueta="Apellido" maxLength={100} value={filtros.apellido} onChange={(e) => setFiltros({ ...filtros, apellido: e.target.value })} error={errores.apellido} estilo={{ flex: "1 1 160px" }} />
        <CampoSelect etiqueta="Carrera" value={filtros.idCarrera} onChange={(e) => setFiltros({ ...filtros, idCarrera: e.target.value })} estilo={{ flex: "1 1 220px" }}>
          <option value="">Todas</option>
          {alfabetico(todas, (c) => c.nombre).map((c) => (
            <option key={c.id} value={c.id}>
              {c.nombre}
              {inactivo(c.estado) ? " (Inactiva)" : ""}
            </option>
          ))}
        </CampoSelect>
        <CampoSelect etiqueta="Estado" value={filtros.estado} onChange={(e) => setFiltros({ ...filtros, estado: e.target.value })} estilo={{ flex: "1 1 120px" }}>
          <OpcionesEstado />
        </CampoSelect>
        <BotonesFiltro onLimpiar={limpiar} buscando={busqueda.buscando} />
      </form>
      <ErrorGeneral texto={busqueda.error} />
      {pagina && (
        <TablaPanel
          minimo={960}
          vacia={pagina.elementos.length === 0}
          mensajeVacio={MENSAJES.SIN_ALUMNOS}
          pie={<Paginacion pagina={pagina.pagina} totalPaginas={pagina.totalPaginas} totalElementos={pagina.totalElementos} tamanio={pagina.tamanio} cantidad={pagina.elementos.length} onIr={busqueda.irAPagina} />}
        >
          <thead>
            <tr>
              <th scope="col" style={{ width: "8%" }}>Legajo</th>
              <th scope="col" style={{ width: "10%" }}>DNI</th>
              <th scope="col" style={{ width: "18%" }}>Apellido y nombre</th>
              <th scope="col" style={{ width: "22%" }}>Correo institucional</th>
              <th scope="col" style={{ width: "19%" }}>Carreras</th>
              <th scope="col" style={{ width: "8%" }}>Estado</th>
              <th scope="col" style={{ width: "15%" }}>Acciones</th>
            </tr>
          </thead>
          <tbody>
            {pagina.elementos.map((a) => (
              <tr key={a.legajo}>
                <td>{a.legajo}</td>
                <td>{a.dni}</td>
                <td style={{ fontWeight: 600 }}>
                  {a.apellido}, {a.nombre}
                </td>
                <td style={{ overflowWrap: "anywhere" }}>{a.correoInstitucional}</td>
                <td>{(a.carreras ?? []).join(" · ")}</td>
                <td>
                  <ChipEstado estado={a.estado} />
                </td>
                <td>
                  <div className="acciones">
                    {inactivo(a.estado) ? (
                      <button type="button" className="btn sm" onClick={() => setPendiente({ tipo: "reactivar", alumno: a })}>
                        Reactivar
                      </button>
                    ) : (
                      <>
                        <button
                          type="button"
                          className="btn ghost sm"
                          onClick={() => {
                            setAviso("");
                            recargarCarreras();
                            setFormulario({ alumno: a });
                          }}
                        >
                          Modificar
                        </button>
                        <button type="button" className="btn danger sm" onClick={() => setPendiente({ tipo: "desactivar", alumno: a })}>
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
        <FormularioAlumno
          alumno={formulario.alumno}
          carreras={todas}
          onGuardado={(mensaje) => {
            setFormulario(null);
            setAviso(mensaje);
            busqueda.recargar();
          }}
          onCancelar={() => {
            setAviso(formulario.alumno ? MENSAJES.MODIFICACION_ALUMNO_CANCELADA : MENSAJES.ALTA_ALUMNO_CANCELADA);
            setFormulario(null);
          }}
        />
      )}

      {pendiente && (
        <Confirmacion
          titulo={pendiente.tipo === "desactivar" ? "Desactivar alumno" : "Reactivar alumno"}
          texto={
            <>
              <strong>
                {pendiente.alumno.apellido}, {pendiente.alumno.nombre} (legajo {pendiente.alumno.legajo})
              </strong>
              <br />
              {pendiente.tipo === "desactivar" ? MENSAJES.CONFIRMAR_DESACTIVAR_ALUMNO : MENSAJES.CONFIRMAR_REACTIVAR_ALUMNO}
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
