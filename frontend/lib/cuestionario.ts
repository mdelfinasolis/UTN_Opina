import type { RespuestaDTO } from "./tipos";

/**
 * Cuestionario de RF10: siete preguntas fijas, iguales a las de `db/seed.sql`. El `id` es el orden
 * (decisión 54), que es el `idPregunta` que espera la API.
 */
export interface Pregunta {
  id: number;
  texto: string;
  tipo: "SI_NO" | "PUNTUACION";
  /** Nombre corto de la característica, para las preguntas puntuadas. */
  caracteristica?: string;
}

export const PREGUNTAS: readonly Pregunta[] = [
  { id: 1, texto: "¿Este docente fue profesor tuyo en esta materia?", tipo: "SI_NO" },
  {
    id: 2,
    texto: "¿Cómo calificarías la claridad del docente al explicar los contenidos de la materia?",
    tipo: "PUNTUACION",
    caracteristica: "Claridad al explicar",
  },
  {
    id: 3,
    texto: "¿Cómo calificarías el trato y la predisposición del docente hacia los estudiantes?",
    tipo: "PUNTUACION",
    caracteristica: "Trato y predisposición",
  },
  {
    id: 4,
    texto: "¿Cómo calificarías la dinámica de las clases en cuanto a interés y participación?",
    tipo: "PUNTUACION",
    caracteristica: "Dinámica de las clases",
  },
  {
    id: 5,
    texto:
      "¿Cómo calificarías la adecuación de las explicaciones al nivel y a los conocimientos esperados para la materia?",
    tipo: "PUNTUACION",
    caracteristica: "Adecuación de las explicaciones",
  },
  {
    id: 6,
    texto:
      "¿Cómo calificarías la adecuación del nivel de exigencia del docente respecto de los contenidos y objetivos de la materia?",
    tipo: "PUNTUACION",
    caracteristica: "Nivel de exigencia",
  },
  { id: 7, texto: "¿Recomendarías cursar esta materia con este docente?", tipo: "SI_NO" },
];

/** Respuestas en edición: por id de pregunta, un número de arañas o Sí/No. */
export type Respuestas = Record<number, number | boolean | undefined>;

/** Convierte las respuestas del formulario al formato de la API. */
export function aRespuestasDTO(respuestas: Respuestas): RespuestaDTO[] {
  return PREGUNTAS.map((p) => {
    const valor = respuestas[p.id];
    return p.tipo === "SI_NO"
      ? { idPregunta: p.id, aranias: null, valorSiNo: typeof valor === "boolean" ? valor : null }
      : { idPregunta: p.id, aranias: typeof valor === "number" ? valor : null, valorSiNo: null };
  });
}

/** Convierte las respuestas de la API al formato del formulario. */
export function deRespuestasDTO(respuestas: RespuestaDTO[]): Respuestas {
  const resultado: Respuestas = {};
  respuestas.forEach((r) => {
    resultado[r.idPregunta] = r.valorSiNo ?? r.aranias ?? undefined;
  });
  return resultado;
}

/** @returns los ids de las preguntas sin responder */
export function sinResponder(respuestas: Respuestas): number[] {
  return PREGUNTAS.filter((p) => respuestas[p.id] === undefined).map((p) => p.id);
}
