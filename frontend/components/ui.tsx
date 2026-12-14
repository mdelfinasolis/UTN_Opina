"use client";

import { useEffect, useId, useRef, type ReactNode } from "react";
import { arania, unDecimal } from "@/lib/formato";
import { MENSAJES } from "@/lib/mensajes";

/* ------------------------------------------------------------------ Arañas (RF11 y RF13) */

/** Ícono de araña del prototipo. */
function IconoArania({ tamanio, color }: { tamanio: number; color: string }) {
  return (
    <svg width={tamanio} height={tamanio} viewBox="0 0 24 24" aria-hidden="true" style={{ color }}>
      <g fill="currentColor">
        <circle cx="12" cy="7.5" r="3" />
        <ellipse cx="12" cy="15" rx="4" ry="5" />
      </g>
      <g stroke="currentColor" strokeWidth="1.6" fill="none" strokeLinecap="round">
        <path d="M9.5 11 5 8 3 3.5M14.5 11 19 8l2-4.5M8.5 14H3.5L2 17.5M15.5 14h5l1.5 3.5M9 17l-3.5 3L5 23M15 17l3.5 3 .5 3" />
      </g>
    </svg>
  );
}

/**
 * Escala de 5 arañas de solo lectura. Se pintan las arañas hasta el valor redondeado.
 *
 * @param valor puntuación de 1 a 5 (con decimales)
 */
export function Aranias({ valor, tamanio = 20 }: { valor: number; tamanio?: number }) {
  const lleno = Math.round(valor);
  return (
    <span role="img" aria-label={`${unDecimal(valor)} de 5 arañas`} style={{ display: "flex", gap: 2 }}>
      {[1, 2, 3, 4, 5].map((n) => (
        <IconoArania key={n} tamanio={tamanio} color={n <= lleno ? "var(--arania-on)" : "var(--arania-off)"} />
      ))}
    </span>
  );
}

/** Selector de 1 a 5 arañas para el cuestionario (CU09 y CU12). */
export function SelectorAranias({
  valor,
  onCambio,
  etiqueta,
}: {
  valor: number | undefined;
  onCambio: (n: number) => void;
  etiqueta: string;
}) {
  return (
    <div style={{ display: "flex", flexWrap: "wrap", alignItems: "center", gap: "6px 14px" }}>
      <div role="radiogroup" aria-label={etiqueta} style={{ display: "flex" }}>
        {[1, 2, 3, 4, 5].map((n) => (
          <button
            key={n}
            type="button"
            role="radio"
            aria-checked={valor === n}
            aria-label={arania(n)}
            className="sp"
            onClick={() => onCambio(n)}
          >
            <IconoArania tamanio={30} color={valor !== undefined && n <= valor ? "var(--arania-on)" : "var(--arania-off)"} />
          </button>
        ))}
      </div>
      <span style={{ font: "500 14px var(--font-texto)", color: "var(--texto-suave)" }}>
        {valor ? `${valor} de 5` : "Elegí de 1 a 5 arañas"}
      </span>
    </div>
  );
}

/* ------------------------------------------------------------------ Mensajes */

/** Barra de aviso con botón "Aceptar" (confirmaciones y cancelaciones de las fichas). */
export function Aviso({ texto, onCerrar }: { texto: string; onCerrar: () => void }) {
  if (!texto) {
    return null;
  }
  return (
    <div role="status" className="aviso">
      <span>{texto}</span>
      <button type="button" className="btn blanco" onClick={onCerrar}>
        Aceptar
      </button>
    </div>
  );
}

/** Mensaje de error general de un formulario o una pantalla. */
export function ErrorGeneral({ texto }: { texto: string }) {
  if (!texto) {
    return null;
  }
  return (
    <div role="alert" className="alerta error">
      <span>{texto}</span>
    </div>
  );
}

/** Recuadro punteado para listas vacías (mensajes de las fichas). */
export function Vacio({ children }: { children: ReactNode }) {
  return <div className="vacio">{children}</div>;
}

/** Indicador de carga. */
export function Cargando({ texto = "Cargando…" }: { texto?: string }) {
  return (
    <div className="cargando" role="status" aria-live="polite">
      {texto}
    </div>
  );
}

/** Leyenda de RNF14. */
export function LeyendaValoraciones({ extra }: { extra?: string }) {
  return (
    <p className="leyenda">
      {MENSAJES.LEYENDA_VALORACIONES}.{extra ? ` ${extra}` : ""}
    </p>
  );
}

/** Etiqueta gris "Inactiva" o "Inactivo". */
export function Insignia({ femenino }: { femenino?: boolean }) {
  return <span className="insignia">{femenino ? "Inactiva" : "Inactivo"}</span>;
}

/** Círculo con iniciales. */
export function Avatar({ texto, tamanio = 44, oscuro }: { texto: string; tamanio?: number; oscuro?: boolean }) {
  return (
    <span className={oscuro ? "avatar oscuro" : "avatar"} style={{ width: tamanio, height: tamanio }} aria-hidden="true">
      {texto}
    </span>
  );
}

/* ------------------------------------------------------------------ Campos */

/** Propiedades comunes de un campo con etiqueta y error. */
interface PropsCampo {
  etiqueta: string;
  error?: string;
  ayuda?: string;
  estilo?: React.CSSProperties;
}

/** Campo de texto con su etiqueta y su mensaje de error. */
export function Campo({
  etiqueta,
  error,
  ayuda,
  estilo,
  ...input
}: PropsCampo & React.InputHTMLAttributes<HTMLInputElement>) {
  const id = useId();
  return (
    <label className="lab" style={estilo}>
      {etiqueta}
      <input
        className="in"
        aria-invalid={error ? true : undefined}
        aria-describedby={error ? `${id}-error` : undefined}
        {...input}
      />
      {ayuda && !error && <span className="ayuda">{ayuda}</span>}
      {error && (
        <span id={`${id}-error`} className="error-campo">
          {error}
        </span>
      )}
    </label>
  );
}

/** Área de texto con etiqueta y error. */
export function CampoArea({
  etiqueta,
  error,
  estilo,
  ...area
}: PropsCampo & React.TextareaHTMLAttributes<HTMLTextAreaElement>) {
  const id = useId();
  return (
    <label className="lab" style={estilo}>
      {etiqueta}
      <textarea
        className="in"
        rows={3}
        aria-invalid={error ? true : undefined}
        aria-describedby={error ? `${id}-error` : undefined}
        {...area}
      />
      {error && (
        <span id={`${id}-error`} className="error-campo">
          {error}
        </span>
      )}
    </label>
  );
}

/** Select con etiqueta y error. */
export function CampoSelect({
  etiqueta,
  error,
  estilo,
  children,
  ...select
}: PropsCampo & React.SelectHTMLAttributes<HTMLSelectElement>) {
  const id = useId();
  return (
    <label className="lab" style={estilo}>
      {etiqueta}
      <select
        className="in"
        aria-invalid={error ? true : undefined}
        aria-describedby={error ? `${id}-error` : undefined}
        {...select}
      >
        {children}
      </select>
      {error && (
        <span id={`${id}-error`} className="error-campo">
          {error}
        </span>
      )}
    </label>
  );
}

/* ------------------------------------------------------------------ Modales */

/**
 * Ventana modal accesible: foco inicial adentro, Escape cancela y el fondo no se desplaza.
 */
export function Modal({
  titulo,
  children,
  onCancelar,
  ancho = 520,
}: {
  titulo: string;
  children: ReactNode;
  onCancelar: () => void;
  ancho?: number;
}) {
  const caja = useRef<HTMLDivElement>(null);
  const cancelar = useRef(onCancelar);
  const idTitulo = useId();
  useEffect(() => {
    cancelar.current = onCancelar;
  }, [onCancelar]);
  // Solo al abrir: foco en el primer campo editable, Escape para cancelar y el fondo quieto.
  useEffect(() => {
    const anterior = document.activeElement as HTMLElement | null;
    const primero = caja.current?.querySelector<HTMLElement>("input:not([readonly]), select, textarea, button");
    primero?.focus();
    const alPresionar = (e: KeyboardEvent) => {
      if (e.key === "Escape") {
        cancelar.current();
      }
    };
    document.addEventListener("keydown", alPresionar);
    document.body.style.overflow = "hidden";
    return () => {
      document.removeEventListener("keydown", alPresionar);
      document.body.style.overflow = "";
      anterior?.focus();
    };
  }, []);
  return (
    <div className="modal-fondo">
      <div ref={caja} role="dialog" aria-modal="true" aria-labelledby={idTitulo} className="modal" style={{ maxWidth: ancho }}>
        <h2 id={idTitulo}>{titulo}</h2>
        {children}
      </div>
    </div>
  );
}

/** Confirmación de una acción con el texto de la ficha. */
export function Confirmacion({
  titulo,
  texto,
  etiquetaConfirmar = "Confirmar",
  procesando,
  error,
  onConfirmar,
  onCancelar,
}: {
  titulo: string;
  texto: ReactNode;
  etiquetaConfirmar?: string;
  procesando?: boolean;
  error?: string;
  onConfirmar: () => void;
  onCancelar: () => void;
}) {
  return (
    <Modal titulo={titulo} onCancelar={onCancelar}>
      <p className="texto">{texto}</p>
      <ErrorGeneral texto={error ?? ""} />
      <div className="botonera">
        <button type="button" className="btn ghost" onClick={onCancelar} disabled={procesando}>
          Cancelar
        </button>
        <button type="button" className="btn" onClick={onConfirmar} disabled={procesando}>
          {procesando ? "Procesando…" : etiquetaConfirmar}
        </button>
      </div>
    </Modal>
  );
}

/* ------------------------------------------------------------------ Paginación */

/** Pie de un listado paginado de 10 elementos. */
export function Paginacion({
  pagina,
  totalPaginas,
  totalElementos,
  tamanio,
  cantidad,
  onIr,
}: {
  pagina: number;
  totalPaginas: number;
  totalElementos: number;
  tamanio: number;
  cantidad: number;
  onIr: (pagina: number) => void;
}) {
  const desde = totalElementos === 0 ? 0 : pagina * tamanio + 1;
  const hasta = pagina * tamanio + cantidad;
  return (
    <div className="paginacion">
      <span>
        Mostrando {totalElementos === 0 ? "0" : `${desde}–${hasta}`} de {totalElementos} · {tamanio} por página
      </span>
      <nav aria-label="Paginación" style={{ display: "flex", gap: 6, alignItems: "center" }}>
        <button type="button" className="btn ghost sm" disabled={pagina <= 0} onClick={() => onIr(pagina - 1)}>
          Anterior
        </button>
        <span aria-current="page" className="btn sm" style={{ cursor: "default" }}>
          {totalPaginas === 0 ? 1 : pagina + 1} de {Math.max(totalPaginas, 1)}
        </span>
        <button
          type="button"
          className="btn ghost sm"
          disabled={pagina + 1 >= totalPaginas}
          onClick={() => onIr(pagina + 1)}
        >
          Siguiente
        </button>
      </nav>
    </div>
  );
}
