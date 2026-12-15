"use client";

import { useState, type ReactNode } from "react";
import { ErrorApi, mensajeDe } from "@/lib/api";
import type { PaginaDTO } from "@/lib/tipos";
import { usePedido } from "@/lib/usePedido";
import type { Errores } from "@/lib/validaciones";

/** Título, bajada y botón de alta de una sección del panel. */
export function EncabezadoPanel({
  titulo,
  bajada,
  alta,
  onAlta,
}: {
  titulo: string;
  bajada: string;
  alta?: string;
  onAlta?: () => void;
}) {
  return (
    <div className="encabezado">
      <div>
        <h1>{titulo}</h1>
        <p>{bajada}</p>
      </div>
      {alta && onAlta && (
        <button type="button" className="btn" onClick={onAlta}>
          + {alta}
        </button>
      )}
    </div>
  );
}

/** Estado de un registro: "Activa"/"Activo", "Inactiva"/"Inactivo" o "Pendiente de activación". */
export function ChipEstado({ estado, femenino }: { estado: string | null; femenino?: boolean }) {
  if (estado === "INACTIVO") {
    return <span className="chip off">{femenino ? "Inactiva" : "Inactivo"}</span>;
  }
  return <span className="chip">{femenino ? "Activa" : "Activo"}</span>;
}

/** Opciones del filtro de estado (por defecto "Todos" / "Todas"). */
export function OpcionesEstado({ femenino }: { femenino?: boolean }) {
  return (
    <>
      <option value="TODOS">{femenino ? "Todas" : "Todos"}</option>
      <option value="ACTIVO">{femenino ? "Activa" : "Activo"}</option>
      <option value="INACTIVO">{femenino ? "Inactiva" : "Inactivo"}</option>
    </>
  );
}

/** Botones "Limpiar" y "Buscar" de los filtros. */
export function BotonesFiltro({ onLimpiar, buscando }: { onLimpiar: () => void; buscando: boolean }) {
  return (
    <div style={{ display: "flex", gap: 8 }}>
      <button type="button" className="btn ghost" onClick={onLimpiar}>
        Limpiar
      </button>
      <button type="submit" className="btn" disabled={buscando}>
        {buscando ? "Buscando…" : "Buscar"}
      </button>
    </div>
  );
}

/** Tabla con su caja y el mensaje de lista vacía. */
export function TablaPanel({
  minimo,
  vacia,
  mensajeVacio,
  pie,
  children,
}: {
  minimo: number;
  vacia: boolean;
  mensajeVacio: string;
  pie?: ReactNode;
  children: ReactNode;
}) {
  return (
    <div className="tabla-caja">
      {vacia ? (
        <div role="status" style={{ padding: 28, textAlign: "center", color: "var(--texto-suave)" }}>
          {mensajeVacio}
        </div>
      ) : (
        <table className="t" style={{ minWidth: minimo }}>
          {children}
        </table>
      )}
      {pie}
    </div>
  );
}

/** Resultado de {@link useBusqueda}. */
export interface Busqueda<T> {
  pagina: PaginaDTO<T> | null;
  buscando: boolean;
  /** Errores de formato de los filtros (400). */
  errores: Errores;
  error: string;
  /** Busca con los filtros dados, desde la página 0. */
  buscar: (filtros: Record<string, string | number | null>) => void;
  /** Cambia de página con los últimos filtros. */
  irAPagina: (n: number) => void;
  /** Repite la última búsqueda (después de un alta, una modificación o una baja). */
  recargar: () => void;
}

/** Filtros y página pedidos en una búsqueda. */
interface PedidoBusqueda {
  filtros: Record<string, string | number | null>;
  pagina: number;
}

/**
 * Búsqueda paginada de los listados del administrador (CU14, CU18, CU22 y CU26). Sin filtros muestra
 * todos los registros (observaciones de las fichas).
 *
 * @param ruta ruta de la API, por ejemplo `/admin/carreras`
 * @param iniciales filtros con los que se busca al abrir la pantalla
 */
export function useBusqueda<T>(ruta: string, iniciales: Record<string, string | number | null>): Busqueda<T> {
  const [actual, setActual] = useState<PedidoBusqueda>({ filtros: iniciales, pagina: 0 });
  const pedido = usePedido<PaginaDTO<T>>(ruta, { ...actual.filtros, pagina: actual.pagina }, true);
  const pagina = pedido.datos ?? null;

  // Si la página quedó vacía (por ejemplo, después de desactivar el único registro de la última), vuelve una.
  if (!pedido.cargando && pagina && pagina.elementos.length === 0 && actual.pagina > 0) {
    setActual({ ...actual, pagina: actual.pagina - 1 });
  }

  const e = pedido.error;
  const errorDeFormato = e instanceof ErrorApi && e.estado === 400;
  return {
    pagina,
    buscando: pedido.cargando,
    errores: errorDeFormato ? e.errores : {},
    error: e && !errorDeFormato ? mensajeDe(e) : "",
    buscar: (filtros) => {
      setActual({ filtros, pagina: 0 });
      pedido.recargar();
    },
    irAPagina: (n) => setActual((a) => ({ ...a, pagina: n })),
    recargar: pedido.recargar,
  };
}

/** Resultado de {@link useListado}. */
export interface Listado<T> {
  lista: T[] | null;
  /** Mensaje de la ficha cuando el listado termina el CU (422) o de error. */
  mensaje: string;
  cargando: boolean;
  recargar: () => void;
}

/**
 * Listado no paginado que, si está vacío, la API informa con 422 y el mensaje de la ficha
 * (decisión 62: CU31, CU32, CU33, CU34 y CU35).
 *
 * @param ruta ruta de la API, o null para no pedir nada todavía
 */
export function useListado<T>(ruta: string | null): Listado<T> {
  const pedido = usePedido<T[]>(ruta);
  return {
    lista: pedido.error ? null : (pedido.datos ?? null),
    mensaje: pedido.error ? mensajeDe(pedido.error) : "",
    cargando: pedido.cargando && !pedido.datos,
    recargar: pedido.recargar,
  };
}

/** Mensaje de una lista vacía con el botón "Aceptar" que termina el CU. */
export function FinDelCaso({ texto, onAceptar }: { texto: string; onAceptar?: () => void }) {
  return (
    <div role="status" style={{ display: "flex", flexWrap: "wrap", alignItems: "center", justifyContent: "space-between", gap: 12, background: "var(--fondo)", borderRadius: 12, padding: "12px 14px", fontSize: 14, color: "var(--texto-2)" }}>
      <span>{texto}</span>
      {onAceptar && (
        <button type="button" className="btn ghost sm" onClick={onAceptar}>
          Aceptar
        </button>
      )}
    </div>
  );
}

/**
 * Lista auxiliar para un select (carreras, materias o docentes), cargada una vez.
 *
 * @param ruta ruta de la API
 * @returns la lista (vacía mientras carga) y una función para volver a cargarla
 */
export function useLista<T>(ruta: string | null): [T[], () => void, boolean] {
  const pedido = usePedido<T[]>(ruta);
  return [pedido.datos ?? [], pedido.recargar, pedido.cargando];
}
