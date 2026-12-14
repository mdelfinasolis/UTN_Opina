import type { SesionDTO } from "./tipos";

/**
 * Persistencia de la sesión en `sessionStorage` (se borra al cerrar la pestaña) y de un aviso pendiente
 * para mostrar después de una navegación (por ejemplo, "Tu sesión expiró por inactividad").
 * Solo se usa en el navegador.
 */

const CLAVE_SESION = "utnopina.sesion";
const CLAVE_AVISO = "utnopina.aviso";

/** @returns la sesión guardada, o null */
export function leerSesion(): SesionDTO | null {
  try {
    const texto = sessionStorage.getItem(CLAVE_SESION);
    return texto ? (JSON.parse(texto) as SesionDTO) : null;
  } catch {
    return null;
  }
}

/** Guarda (o borra, con null) la sesión. */
export function guardarSesion(sesion: SesionDTO | null): void {
  if (sesion) {
    sessionStorage.setItem(CLAVE_SESION, JSON.stringify(sesion));
  } else {
    sessionStorage.removeItem(CLAVE_SESION);
  }
}

/** Deja un aviso para la próxima pantalla. */
export function dejarAviso(texto: string): void {
  sessionStorage.setItem(CLAVE_AVISO, texto);
}

/** @returns el aviso pendiente, sin consumirlo */
export function verAviso(): string {
  return sessionStorage.getItem(CLAVE_AVISO) ?? "";
}

/** Consume el aviso pendiente (después de mostrarlo). */
export function borrarAviso(): void {
  sessionStorage.removeItem(CLAVE_AVISO);
}
