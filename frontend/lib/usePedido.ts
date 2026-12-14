"use client";

import { useCallback, useEffect, useState } from "react";
import { pedir, type OpcionesPedido } from "@/lib/api";

/** Estado de un GET a la API hecho con {@link usePedido}. */
export interface Pedido<T> {
  /** Respuesta del último pedido a esta ruta; durante una recarga se mantiene la anterior. */
  datos: T | undefined;
  /** Error del pedido, si falló. */
  error: unknown;
  /** Si hay un pedido en curso para la ruta actual. */
  cargando: boolean;
  /** Vuelve a pedir la misma ruta (después de un alta, una modificación o una baja). */
  recargar: () => void;
}

interface Respuesta<T> {
  clave: string;
  ruta: string;
  datos?: T;
  error?: unknown;
  /** Última respuesta correcta, de esta ruta o de una anterior. */
  ultimos?: T;
}

/**
 * Pide una ruta de la API cada vez que cambia y expone la respuesta.
 *
 * <p>La respuesta se guarda junto con la ruta y la versión que la pidieron: si no coinciden con las
 * actuales, el pedido está en curso. Así, el estado solo cambia cuando llega la respuesta, nunca dentro
 * del efecto, y una respuesta tardía de una ruta anterior se descarta.</p>
 *
 * @param ruta ruta de la API, o null para no pedir nada
 * @param parametros parámetros de consulta, que forman parte de la clave del pedido
 * @param conservar si mientras se piden otros parámetros (otra página, otros filtros) se sigue viendo la
 *                  última respuesta correcta, en lugar de nada
 */
export function usePedido<T>(
  ruta: string | null,
  parametros?: OpcionesPedido["parametros"],
  conservar = false,
): Pedido<T> {
  const [version, setVersion] = useState(0);
  const [respuesta, setRespuesta] = useState<Respuesta<T> | null>(null);
  const json = JSON.stringify(parametros ?? {});
  const consulta = ruta ? `${ruta}?${json}` : null;
  const clave = consulta ? `${version}|${consulta}` : null;

  useEffect(() => {
    if (!ruta || !clave || !consulta) {
      return;
    }
    let vigente = true;
    pedir<T>(ruta, { parametros: JSON.parse(json) })
      .then((datos) => vigente && setRespuesta({ clave, ruta: consulta, datos, ultimos: datos }))
      .catch((error) => vigente && setRespuesta((previa) => ({ clave, ruta: consulta, error, ultimos: previa?.ultimos })));
    return () => {
      vigente = false;
    };
  }, [ruta, json, consulta, clave]);

  const recargar = useCallback(() => setVersion((v) => v + 1), []);
  const actual = respuesta !== null && respuesta.clave === clave;
  // Mientras se recarga la misma ruta se sigue viendo la respuesta anterior.
  const misma = respuesta !== null && respuesta.ruta === consulta;
  return {
    datos: conservar ? respuesta?.ultimos : misma ? respuesta.datos : undefined,
    error: actual ? respuesta.error : undefined,
    cargando: clave !== null && !actual,
    recargar,
  };
}
