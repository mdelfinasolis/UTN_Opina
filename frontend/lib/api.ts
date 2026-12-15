import { MENSAJES } from "./mensajes";
import { dejarAviso, guardarSesion, leerSesion } from "./sesionAlmacenada";
import type { ErrorDTO } from "./tipos";

/** URL base de la API (`NEXT_PUBLIC_API_URL`). */
export const URL_API = (process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:8080/api").replace(/\/$/, "");

/**
 * Error devuelto por la API: código HTTP, mensaje para mostrar y, en los 400, un mensaje por campo.
 */
export class ErrorApi extends Error {
  /** Código HTTP (0 si no hubo respuesta). */
  readonly estado: number;
  /** Errores por campo (400). */
  readonly errores: Record<string, string>;

  constructor(estado: number, mensaje: string, errores: Record<string, string> = {}) {
    super(mensaje);
    this.estado = estado;
    this.errores = errores;
  }
}

/** Opciones de un pedido. */
export interface OpcionesPedido {
  metodo?: "GET" | "POST" | "PUT" | "DELETE";
  /** Cuerpo JSON. */
  cuerpo?: unknown;
  /** Cuerpo multipart (CU36). */
  formulario?: FormData;
  /** Parámetros de consulta; los vacíos se omiten. */
  parametros?: Record<string, string | number | boolean | null | undefined>;
}

/** Arma la URL con los parámetros no vacíos. */
function armarUrl(ruta: string, parametros?: OpcionesPedido["parametros"]): string {
  const url = new URL(URL_API + ruta, typeof window === "undefined" ? "http://localhost" : window.location.href);
  Object.entries(parametros ?? {}).forEach(([clave, valor]) => {
    if (valor !== null && valor !== undefined && valor !== "") {
      url.searchParams.set(clave, String(valor));
    }
  });
  return url.toString();
}

/**
 * Hace un pedido a la API con el token de la sesión. Si la sesión venció (401 con token), la borra,
 * deja el aviso de la ficha y vuelve al ingreso que corresponde (RNF05).
 *
 * @param ruta ruta desde `/api`, por ejemplo `/consultas/carreras`
 * @param opciones método, cuerpo y parámetros
 * @returns el cuerpo de la respuesta, o undefined si no tiene (204)
 * @throws ErrorApi si la respuesta no es 2xx o no hay conexión
 */
export async function pedir<T = void>(ruta: string, opciones: OpcionesPedido = {}): Promise<T> {
  const sesion = leerSesion();
  const encabezados: Record<string, string> = { Accept: "application/json" };
  if (sesion) {
    encabezados.Authorization = `Bearer ${sesion.token}`;
  }
  let cuerpo: BodyInit | undefined;
  if (opciones.formulario) {
    cuerpo = opciones.formulario;
  } else if (opciones.cuerpo !== undefined) {
    encabezados["Content-Type"] = "application/json";
    cuerpo = JSON.stringify(opciones.cuerpo);
  }
  let respuesta: Response;
  try {
    respuesta = await fetch(armarUrl(ruta, opciones.parametros), {
      method: opciones.metodo ?? "GET",
      headers: encabezados,
      body: cuerpo,
    });
  } catch {
    throw new ErrorApi(0, MENSAJES.ERROR_INESPERADO);
  }
  if (respuesta.ok) {
    const texto = await respuesta.text();
    return (texto ? JSON.parse(texto) : undefined) as T;
  }
  let error: Partial<ErrorDTO> = {};
  try {
    error = (await respuesta.json()) as ErrorDTO;
  } catch {
    // respuesta sin cuerpo JSON
  }
  const mensaje = error.mensaje ?? MENSAJES.ERROR_INESPERADO;
  if (respuesta.status === 401 && sesion) {
    guardarSesion(null);
    dejarAviso(mensaje);
    window.location.assign(sesion.rol === "ADMINISTRADOR" ? "/admin" : "/");
  }
  throw new ErrorApi(respuesta.status, mensaje, error.errores ?? {});
}

/**
 * Mensaje para mostrar de un error cualquiera.
 *
 * @param e error capturado
 * @returns el mensaje de la API, o el genérico
 */
export function mensajeDe(e: unknown): string {
  return e instanceof ErrorApi ? e.message : MENSAJES.ERROR_INESPERADO;
}
