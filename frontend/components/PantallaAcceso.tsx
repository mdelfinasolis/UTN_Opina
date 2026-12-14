import type { ReactNode } from "react";
import LogoUtn from "./LogoUtn";
import { MENSAJES } from "@/lib/mensajes";

/** Beneficios que presenta la pantalla de acceso (prototipo). */
const BENEFICIOS = [
  ["Anónimo de verdad", "Nadie ve quién opinó. La valoración aparece recién con 3 opiniones."],
  ["Por materia y carrera", "Cada docente se valora en el contexto en que dicta."],
  ["En dos minutos", "7 preguntas, con una escala de 1 a 5 arañas."],
] as const;

/**
 * Pantalla de acceso de los alumnos (CU01, CU02 y CU03): presentación a la izquierda y la tarjeta del
 * formulario a la derecha. En pantallas angostas las dos partes se apilan.
 */
export default function PantallaAcceso({ children }: { children: ReactNode }) {
  return (
    <div style={{ display: "flex", flexWrap: "wrap", minHeight: "100vh" }}>
      <section
        style={{
          flex: "1 1 480px",
          background: "var(--marino)",
          color: "#fff",
          padding: "56px clamp(24px, 5vw, 56px) 40px",
          display: "flex",
          flexDirection: "column",
          gap: 40,
          justifyContent: "space-between",
        }}
      >
        <div style={{ display: "flex", alignItems: "center", gap: 14 }}>
          <LogoUtn />
          <div style={{ display: "flex", flexDirection: "column" }}>
            <span style={{ font: "700 22px var(--font-titulo)" }}>UTN Opina</span>
            <span style={{ fontSize: 13, color: "#A9BBD6" }}>Facultad Regional Santa Fe</span>
          </div>
        </div>
        <div style={{ display: "flex", flexDirection: "column", gap: 20, maxWidth: 560 }}>
          <span className="volanta" style={{ fontSize: 13, letterSpacing: "0.12em" }}>
            Antes de inscribirte
          </span>
          <h1 style={{ font: "700 clamp(32px, 4vw, 46px)/1.08 var(--font-titulo)", color: "#fff" }}>
            Elegí tus docentes con la experiencia de quienes ya cursaron.
          </h1>
          <p style={{ fontSize: 17, lineHeight: 1.55, color: "#C9D6EA" }}>
            UTN Opina reúne las opiniones anónimas de los alumnos regulares sobre los docentes de cada materia y
            carrera.
          </p>
          <div
            style={{
              display: "grid",
              gridTemplateColumns: "repeat(auto-fit, minmax(150px, 1fr))",
              gap: 14,
              marginTop: 12,
            }}
          >
            {BENEFICIOS.map(([titulo, texto]) => (
              <div
                key={titulo}
                style={{
                  background: "var(--marino-2)",
                  borderRadius: 14,
                  padding: 18,
                  display: "flex",
                  flexDirection: "column",
                  gap: 8,
                }}
              >
                <span style={{ font: "600 15px var(--font-texto)" }}>{titulo}</span>
                <span style={{ fontSize: 13, lineHeight: 1.45, color: "#B6C6DE" }}>{texto}</span>
              </div>
            ))}
          </div>
        </div>
        <p style={{ fontSize: 12, lineHeight: 1.5, color: "#8EA3C4", maxWidth: 520 }}>
          {MENSAJES.LEYENDA_VALORACIONES}.
        </p>
      </section>
      <main
        style={{
          flex: "1 1 480px",
          display: "flex",
          alignItems: "center",
          justifyContent: "center",
          padding: "48px 24px",
        }}
      >
        <div
          style={{
            width: "100%",
            maxWidth: 440,
            background: "#fff",
            border: "1px solid var(--borde)",
            borderRadius: 20,
            padding: 32,
            display: "flex",
            flexDirection: "column",
            gap: 22,
            boxShadow: "0 12px 40px rgba(10,31,68,0.08)",
          }}
        >
          {children}
        </div>
      </main>
    </div>
  );
}

/** Título y bajada de un paso del formulario de acceso. */
export function TituloAcceso({ paso, titulo, bajada }: { paso?: string; titulo: string; bajada?: string }) {
  return (
    <div style={{ display: "flex", flexDirection: "column", gap: 4 }}>
      {paso && <span style={{ font: "600 12px var(--font-texto)", color: "var(--azul)" }}>{paso}</span>}
      <h2 style={{ font: "700 24px var(--font-titulo)" }}>{titulo}</h2>
      {bajada && <span style={{ fontSize: 14, lineHeight: 1.5, color: "var(--texto-tenue)" }}>{bajada}</span>}
    </div>
  );
}

/**
 * Resultado que termina el CU (éxito o mensaje de la ficha) con el botón "Aceptar".
 */
export function ResultadoAcceso({
  texto,
  exito,
  onAceptar,
}: {
  texto: string;
  exito?: boolean;
  onAceptar: () => void;
}) {
  return (
    <div
      role={exito ? "status" : "alert"}
      style={{ display: "flex", flexDirection: "column", gap: 16, alignItems: "center", textAlign: "center", padding: "12px 0" }}
    >
      {exito && (
        <div
          style={{
            width: 64,
            height: 64,
            borderRadius: "50%",
            background: "var(--azul-claro)",
            display: "flex",
            alignItems: "center",
            justifyContent: "center",
          }}
        >
          <svg width="30" height="30" viewBox="0 0 24 24" fill="none" stroke="#1B4F9C" strokeWidth="2.4" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
            <path d="M5 12.5 10 17 19 7" />
          </svg>
        </div>
      )}
      <h2 style={{ font: `700 ${exito ? 24 : 20}px var(--font-titulo)` }}>{texto}</h2>
      <button type="button" className="btn" style={{ width: "100%" }} onClick={onAceptar} autoFocus>
        Aceptar
      </button>
    </div>
  );
}
