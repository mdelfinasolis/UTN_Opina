/**
 * Mensajes de las fichas que muestra solo el frontend (la API no interviene, porque la operación se
 * cancela antes de enviarla). El resto de los textos está en `mensajes.ts`.
 */
export const TEXTOS = {
  /** CU01, flujo de excepción. */
  REGISTRO_CANCELADO: "La operación de registro ha sido cancelada",
  /** CU03, flujo de excepción. */
  RESTABLECIMIENTO_CANCELADO: "La operación de restablecimiento de contraseña ha sido cancelada",
  /** CU06, flujo de excepción. */
  MODIFICACION_CONTRASENA_CANCELADA: "La operación de modificación de contraseña ha sido cancelada",
} as const;
