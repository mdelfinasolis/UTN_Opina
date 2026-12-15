/** Utilidades de presentación compartidas por las pantallas. */

const COMPARADOR = new Intl.Collator("es-AR", { sensitivity: "base" });

/** Orden alfabético en español (ignora mayúsculas y tildes). */
export function alfabetico<T>(lista: readonly T[], clave: (e: T) => string): T[] {
  return [...lista].sort((a, b) => COMPARADOR.compare(clave(a), clave(b)));
}

/** Número con un decimal y coma decimal (RF13: "4,3"). */
export function unDecimal(valor: number | null | undefined): string {
  return valor === null || valor === undefined
    ? ""
    : valor.toLocaleString("es-AR", { minimumFractionDigits: 1, maximumFractionDigits: 1 });
}

/** Iniciales para los avatares: "Gómez, Laura" → "LG"; "Camila Herrera" → "CH". */
export function iniciales(nombre: string): string {
  const partes = nombre.includes(",")
    ? nombre.split(",").map((p) => p.trim()).reverse()
    : nombre.trim().split(/\s+/);
  return partes
    .filter(Boolean)
    .slice(0, 2)
    .map((p) => p[0].toLocaleUpperCase("es-AR"))
    .join("");
}

/** "3" → "3.º año". */
export function anioPlan(anio: number): string {
  return `${anio}.º año`;
}

/** "1 opinión" / "12 opiniones". */
export function cantidadOpiniones(n: number): string {
  return n === 1 ? "1 opinión" : `${n} opiniones`;
}

/** Cantidad de puntos de una respuesta puntuada: "1 punto" / "3 puntos". */
export function puntos(n: number): string {
  return n === 1 ? "1 punto" : `${n} puntos`;
}

/** true si el estado es inactivo. */
export function inactivo(estado: string | null | undefined): boolean {
  return estado === "INACTIVO";
}
