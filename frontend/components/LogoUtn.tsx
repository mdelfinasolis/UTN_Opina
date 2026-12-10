"use client";

import { useState } from "react";

/** Propiedades del logo institucional. */
interface LogoUtnProps {
  /** Lado del cuadro en píxeles. */
  tamanio?: number;
  /** Variante de color: sobre fondo oscuro (marino) o claro. */
  variante?: "oscuro" | "claro";
}

/**
 * Lugar reservado para el logo de la UTN. Carga `/logo-utn.png` (carpeta `public/`);
 * si el archivo todavía no existe, muestra un recuadro con el texto "Logo UTN", como en el prototipo.
 */
export default function LogoUtn({ tamanio = 56, variante = "oscuro" }: LogoUtnProps) {
  const [sinImagen, setSinImagen] = useState(false);
  const estilo = {
    width: tamanio,
    height: tamanio,
    borderRadius: 12,
    flex: "none" as const,
  };

  if (sinImagen) {
    return (
      <div
        aria-label="Logo UTN"
        style={{
          ...estilo,
          background: variante === "oscuro" ? "#1B3563" : "#E6EDF7",
          color: variante === "oscuro" ? "#9FB3D1" : "#5A6478",
          fontSize: 11,
          display: "flex",
          alignItems: "center",
          justifyContent: "center",
          textAlign: "center",
        }}
      >
        Logo UTN
      </div>
    );
  }

  return (
    // Se usa <img> para poder detectar la ausencia del archivo y mostrar el recuadro de reemplazo.
    // eslint-disable-next-line @next/next/no-img-element
    <img
      src="/logo-utn.png"
      alt="Logo UTN"
      style={{ ...estilo, objectFit: "contain" }}
      onError={() => setSinImagen(true)}
    />
  );
}
