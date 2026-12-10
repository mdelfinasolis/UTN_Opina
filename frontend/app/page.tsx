import LogoUtn from "@/components/LogoUtn";

/**
 * Pantalla de acceso de alumnos (se completa en la etapa 3: CU01, CU02 y CU03).
 * Por ahora muestra la identidad visual del prototipo.
 */
export default function Inicio() {
  return (
    <main
      style={{
        minHeight: "100vh",
        background: "var(--marino)",
        color: "#fff",
        display: "flex",
        alignItems: "center",
        justifyContent: "center",
        padding: 24,
      }}
    >
      <div style={{ display: "flex", alignItems: "center", gap: 14 }}>
        <LogoUtn />
        <div style={{ display: "flex", flexDirection: "column" }}>
          <span style={{ font: "700 22px var(--font-titulo)" }}>UTN Opina</span>
          <span style={{ fontSize: 13, color: "#A9BBD6" }}>Facultad Regional Santa Fe</span>
        </div>
      </div>
    </main>
  );
}
