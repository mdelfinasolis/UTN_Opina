import SimboloUtn from "./SimboloUtn";

/** Propiedades del logo institucional. */
interface LogoUtnProps {
  /** Lado del cuadro en píxeles. */
  tamanio?: number;
  /** Variante de color: sobre fondo oscuro (marino) o claro. */
  variante?: "oscuro" | "claro";
}

/**
 * Logo de la UTN: el símbolo institucional en azul sobre fondos claros y en blanco sobre el marino.
 */
export default function LogoUtn({ tamanio = 56, variante = "oscuro" }: LogoUtnProps) {
  return (
    <span role="img" aria-label="Logo UTN" style={{ display: "inline-flex", flex: "none" }}>
      <SimboloUtn tamanio={tamanio} color={variante === "oscuro" ? "#ffffff" : "var(--azul)"} />
    </span>
  );
}
