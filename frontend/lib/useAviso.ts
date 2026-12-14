"use client";

import { useEffect, useState } from "react";
import { borrarAviso, verAviso } from "./sesionAlmacenada";

/**
 * Estado del aviso de una pantalla. Arranca con el aviso que dejó la pantalla anterior
 * (por ejemplo, "Tu opinión fue modificada correctamente" al volver a Mis opiniones).
 *
 * @returns el aviso y su setter
 */
export function useAviso(): [string, (texto: string) => void] {
  const [aviso, setAviso] = useState(() => verAviso());
  useEffect(() => {
    borrarAviso();
  }, []);
  return [aviso, setAviso];
}
