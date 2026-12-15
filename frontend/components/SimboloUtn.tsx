/**
 * Símbolo de la UTN dibujado en SVG: un eje vertical, un travesaño y dos semicírculos
 * enfrentados. Toma el color de `currentColor`, así sirve como logo y como "araña" de puntaje.
 *
 * Geometría (224 × 268): eje y travesaño de 44 de ancho; semicírculos de radio
 * exterior 112 e interior 68, centrados en el borde superior e inferior.
 */
export const VIEWBOX_SIMBOLO_UTN = "-22 0 268 268";

export function TrazosSimboloUtn() {
  return (
    <g fill="currentColor">
      <path d="M0 0A112 112 0 0 0 224 0H180A68 68 0 0 1 44 0Z" />
      <path d="M0 268A112 112 0 0 1 224 268H180A68 68 0 0 0 44 268Z" />
      <rect x="90" y="0" width="44" height="268" />
      <rect x="0" y="112" width="224" height="44" />
    </g>
  );
}

/** Símbolo de la UTN cuadrado, del color indicado. */
export default function SimboloUtn({ tamanio, color }: { tamanio: number; color: string }) {
  return (
    <svg width={tamanio} height={tamanio} viewBox={VIEWBOX_SIMBOLO_UTN} aria-hidden="true" style={{ color, flex: "none" }}>
      <TrazosSimboloUtn />
    </svg>
  );
}
