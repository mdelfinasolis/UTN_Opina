"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useEffect, useRef, useState, type FormEvent } from "react";
import PantallaAcceso, { ResultadoAcceso, TituloAcceso } from "@/components/PantallaAcceso";
import { useSesion } from "@/components/ProveedorSesion";
import { Aviso, Campo, ErrorGeneral } from "@/components/ui";
import { ErrorApi, mensajeDe, pedir } from "@/lib/api";
import { MENSAJES } from "@/lib/mensajes";
import { TEXTOS } from "@/lib/textos";
import type { SesionDTO } from "@/lib/tipos";
import { useAviso } from "@/lib/useAviso";
import { sinErrores, Validador, type Errores } from "@/lib/validaciones";

/** Pasos de la tarjeta de acceso. */
type Vista = "ingreso" | "registro" | "codigo" | "contrasena" | "resultado";

/** Pestañas "Iniciar sesión" / "Registrarse". */
function Pestanias({ vista, onCambiar }: { vista: Vista; onCambiar: (v: Vista) => void }) {
  const estilo = (activa: boolean) => ({
    font: "600 14px var(--font-texto)",
    minHeight: 44,
    border: 0,
    borderRadius: 9,
    cursor: "pointer",
    background: activa ? "#fff" : "transparent",
    color: "var(--marino)",
    boxShadow: activa ? "0 1px 3px rgba(10,31,68,0.12)" : "none",
  });
  return (
    <div role="tablist" className="dos-columnas" style={{ gap: 4, background: "#EEF1F6", borderRadius: 12, padding: 4 }}>
      <button type="button" role="tab" aria-selected={vista === "ingreso"} style={estilo(vista === "ingreso")} onClick={() => onCambiar("ingreso")}>
        Iniciar sesión
      </button>
      <button type="button" role="tab" aria-selected={vista !== "ingreso"} style={estilo(vista !== "ingreso")} onClick={() => onCambiar("registro")}>
        Registrarse
      </button>
    </div>
  );
}

/** Campo de 6 dígitos del código de verificación (CU01, paso 9). */
function CampoCodigo({ valor, onCambio, error }: { valor: string; onCambio: (v: string) => void; error?: string }) {
  const casillas = useRef<(HTMLInputElement | null)[]>([]);
  const digitos = valor.padEnd(6, " ").slice(0, 6).split("");
  const escribir = (i: number, texto: string) => {
    const nuevos = texto.replace(/\D/g, "");
    if (nuevos.length > 1) {
      onCambio(nuevos.slice(0, 6));
      casillas.current[Math.min(nuevos.length, 5)]?.focus();
      return;
    }
    const lista = [...digitos];
    lista[i] = nuevos || " ";
    onCambio(lista.join("").trimEnd().replace(/ /g, ""));
    if (nuevos && i < 5) {
      casillas.current[i + 1]?.focus();
    }
  };
  return (
    <fieldset style={{ border: 0, padding: 0, margin: 0, display: "flex", flexDirection: "column", gap: 6 }}>
      <legend className="lab" style={{ marginBottom: 6 }}>
        Código de verificación
      </legend>
      <div style={{ display: "grid", gridTemplateColumns: "repeat(6, minmax(0, 1fr))", gap: 8 }}>
        {digitos.map((d, i) => (
          <input
            key={i}
            ref={(el) => {
              casillas.current[i] = el;
            }}
            className="in"
            aria-label={`Dígito ${i + 1}`}
            aria-invalid={error ? true : undefined}
            inputMode="numeric"
            autoComplete={i === 0 ? "one-time-code" : "off"}
            maxLength={i === 0 ? 6 : 1}
            value={d.trim()}
            onChange={(e) => escribir(i, e.target.value)}
            onKeyDown={(e) => {
              if (e.key === "Backspace" && !d.trim() && i > 0) {
                casillas.current[i - 1]?.focus();
              }
            }}
            style={{ textAlign: "center", font: "600 22px var(--font-texto)", padding: 0 }}
          />
        ))}
      </div>
      {error && <span className="error-campo">{error}</span>}
    </fieldset>
  );
}

/**
 * Acceso de alumnos: CU02 Iniciar sesión y CU01 Registrarse (pasos 1 a 3). "Olvidé mi contraseña" lleva a
 * CU03. Con una sesión abierta, redirige a la pantalla principal del rol.
 */
export default function Acceso() {
  const router = useRouter();
  const { sesion, abrir } = useSesion();
  const [aviso, setAviso] = useAviso();
  const [vista, setVista] = useState<Vista>("ingreso");
  const [errores, setErrores] = useState<Errores>({});
  const [error, setError] = useState("");
  const [info, setInfo] = useState("");
  const [procesando, setProcesando] = useState(false);
  const [resultado, setResultado] = useState<{ texto: string; exito: boolean } | null>(null);
  const [legajo, setLegajo] = useState("");
  const [contrasena, setContrasena] = useState("");
  const [dni, setDni] = useState("");
  const [correo, setCorreo] = useState("");
  const [codigo, setCodigo] = useState("");
  const [nueva, setNueva] = useState("");
  const [confirmacion, setConfirmacion] = useState("");

  useEffect(() => {
    if (sesion) {
      router.replace(sesion.rol === "ADMINISTRADOR" ? "/admin" : "/opiniones");
    }
  }, [sesion, router]);

  const irA = (v: Vista) => {
    setVista(v);
    setErrores({});
    setError("");
    setInfo("");
    if (v === "registro") {
      setCodigo("");
      setNueva("");
      setConfirmacion("");
    }
  };

  const cancelarRegistro = () => {
    irA("ingreso");
    setAviso(TEXTOS.REGISTRO_CANCELADO);
  };

  /** Mensajes que terminan el CU: se muestran con "Aceptar" y se vuelve al ingreso. */
  const terminar = (texto: string, exito = false) => {
    setResultado({ texto, exito });
    setVista("resultado");
  };

  const ejecutar = async (accion: () => Promise<void>, alFallar: (e: ErrorApi) => void) => {
    setProcesando(true);
    setError("");
    setInfo("");
    try {
      await accion();
    } catch (e) {
      if (e instanceof ErrorApi) {
        alFallar(e);
      } else {
        setError(mensajeDe(e));
      }
    } finally {
      setProcesando(false);
    }
  };

  /** CU02. */
  const ingresar = (e: FormEvent) => {
    e.preventDefault();
    const v = new Validador().legajo("legajo", legajo).obligatorio("contrasena", contrasena).resultado();
    if (contrasena.length > 64) {
      v.contrasena = MENSAJES.FORMATO_CONTRASENA_INGRESO;
    }
    setErrores(v);
    if (!sinErrores(v)) {
      return;
    }
    void ejecutar(
      async () => {
        const s = await pedir<SesionDTO>("/acceso/ingreso", {
          metodo: "POST",
          cuerpo: { legajo: Number(legajo), contrasena },
        });
        abrir(s);
      },
      (e) => {
        setErrores(e.errores);
        if (e.estado === 403) {
          terminar(e.message);
        } else if (e.estado !== 400) {
          setError(e.message);
          setContrasena("");
        }
      },
    );
  };

  /** CU01, pasos 3 a 9. */
  const solicitarCodigo = (e?: FormEvent) => {
    e?.preventDefault();
    const v = new Validador().legajo("legajo", legajo).dni("dni", dni).correo("correoInstitucional", correo).resultado();
    setErrores(v);
    if (!sinErrores(v)) {
      return;
    }
    void ejecutar(
      async () => {
        await pedir("/acceso/registro", {
          metodo: "POST",
          cuerpo: { legajo: Number(legajo), dni: dni.trim(), correoInstitucional: correo.trim() },
        });
        setErrores({});
        setCodigo("");
        setVista("codigo");
        setInfo(MENSAJES.CODIGO_ENVIADO);
      },
      (e) => {
        setErrores(e.errores);
        if (e.message === MENSAJES.CORREO_NO_COINCIDE || e.estado === 400) {
          setError(e.estado === 400 ? "" : e.message);
        } else {
          terminar(e.message);
        }
      },
    );
  };

  /** CU01, pasos 10 a 12. */
  const verificar = (e: FormEvent) => {
    e.preventDefault();
    const v = new Validador().codigo("codigo", codigo).resultado();
    setErrores(v);
    if (!sinErrores(v)) {
      return;
    }
    void ejecutar(
      async () => {
        await pedir(`/acceso/registro/${Number(legajo)}/verificacion`, { metodo: "POST", parametros: { codigo } });
        setErrores({});
        setVista("contrasena");
      },
      (e) => {
        if (e.message === MENSAJES.CODIGO_VENCIDO) {
          setCodigo("");
          setInfo(e.message);
        } else if (e.estado === 503) {
          terminar(e.message);
        } else {
          setErrores(e.errores);
          setError(e.estado === 400 ? "" : e.message);
        }
      },
    );
  };

  /** CU01, pasos 13 a 17. */
  const definirContrasena = (e: FormEvent) => {
    e.preventDefault();
    const v = new Validador().contrasenaNueva("nuevaContrasena", nueva, "confirmacion", confirmacion).resultado();
    setErrores(v);
    if (!sinErrores(v)) {
      return;
    }
    void ejecutar(
      async () => {
        await pedir(`/acceso/registro/${Number(legajo)}/contrasena`, {
          metodo: "POST",
          cuerpo: { nuevaContrasena: nueva, confirmacion },
        });
        setContrasena("");
        terminar(MENSAJES.CUENTA_ACTIVADA, true);
      },
      (e) => {
        if (e.message === MENSAJES.CODIGO_VENCIDO) {
          setCodigo("");
          setVista("codigo");
          setInfo(e.message);
        } else {
          setErrores(e.errores);
          setError(e.estado === 400 ? "" : e.message);
        }
      },
    );
  };

  if (sesion) {
    return null;
  }

  const botonesRegistro = (etiqueta: string) => (
    <div className="dos-columnas">
      <button type="button" className="btn ghost" onClick={cancelarRegistro} disabled={procesando}>
        Cancelar
      </button>
      <button type="submit" className="btn" disabled={procesando}>
        {procesando ? "Procesando…" : etiqueta}
      </button>
    </div>
  );

  return (
    <PantallaAcceso>
      <Aviso texto={aviso} onCerrar={() => setAviso("")} />
      {vista !== "resultado" && <Pestanias vista={vista} onCambiar={irA} />}

      {vista === "ingreso" && (
        <form onSubmit={ingresar} noValidate style={{ display: "flex", flexDirection: "column", gap: 16 }}>
          <TituloAcceso titulo="¡Hola de nuevo!" bajada="Ingresá con tu legajo y tu contraseña." />
          <Campo etiqueta="Legajo" inputMode="numeric" maxLength={5} placeholder="Ej.: 24817" autoComplete="username" value={legajo} onChange={(e) => setLegajo(e.target.value.replace(/\D/g, ""))} error={errores.legajo} />
          <Campo etiqueta="Contraseña" type="password" maxLength={64} placeholder="Tu contraseña" autoComplete="current-password" value={contrasena} onChange={(e) => setContrasena(e.target.value)} error={errores.contrasena} />
          <div style={{ display: "flex", justifyContent: "flex-end", marginTop: -6 }}>
            <Link href="/restablecer" className="link" style={{ display: "inline-flex", alignItems: "center" }}>
              Olvidé mi contraseña
            </Link>
          </div>
          <ErrorGeneral texto={error} />
          <button type="submit" className="btn" disabled={procesando}>
            {procesando ? "Ingresando…" : "Ingresar"}
          </button>
          <div style={{ borderTop: "1px solid #E6EAF0", paddingTop: 14, display: "flex", justifyContent: "center", gap: 6, fontSize: 13, color: "var(--texto-tenue)", alignItems: "center", flexWrap: "wrap" }}>
            ¿Sos administrador?{" "}
            <Link href="/admin" style={{ fontWeight: 600 }}>
              Acceso administrador
            </Link>
          </div>
        </form>
      )}

      {vista === "registro" && (
        <form onSubmit={solicitarCodigo} noValidate style={{ display: "flex", flexDirection: "column", gap: 16 }}>
          <TituloAcceso paso="PASO 1 DE 3" titulo="Activá tu cuenta" bajada="Usá los datos con los que te cargó la facultad." />
          <Campo etiqueta="Legajo" inputMode="numeric" maxLength={5} placeholder="Ej.: 24817" value={legajo} onChange={(e) => setLegajo(e.target.value.replace(/\D/g, ""))} error={errores.legajo} />
          <Campo etiqueta="DNI" inputMode="numeric" maxLength={8} placeholder="Sin puntos" value={dni} onChange={(e) => setDni(e.target.value.replace(/\D/g, ""))} error={errores.dni} />
          <Campo etiqueta="Correo institucional" type="email" maxLength={100} placeholder="usuario@frsf.utn.edu.ar" autoComplete="email" value={correo} onChange={(e) => setCorreo(e.target.value)} error={errores.correoInstitucional} />
          <ErrorGeneral texto={error} />
          {botonesRegistro("Continuar")}
        </form>
      )}

      {vista === "codigo" && (
        <form onSubmit={verificar} noValidate style={{ display: "flex", flexDirection: "column", gap: 16 }}>
          <TituloAcceso paso="PASO 2 DE 3" titulo="Revisá tu correo" bajada="Ingresá el código de 6 dígitos que te enviamos. Vence en 15 minutos." />
          {info && (
            <div className="info" role="status">
              {info}
            </div>
          )}
          <CampoCodigo valor={codigo} onCambio={setCodigo} error={errores.codigo} />
          <ErrorGeneral texto={errores.codigo ? "" : error} />
          {botonesRegistro("Verificar")}
        </form>
      )}

      {vista === "contrasena" && (
        <form onSubmit={definirContrasena} noValidate style={{ display: "flex", flexDirection: "column", gap: 16 }}>
          <TituloAcceso paso="PASO 3 DE 3" titulo="Creá tu contraseña" bajada="Entre 8 y 64 caracteres, con al menos una mayúscula, una minúscula y un número, sin espacios." />
          <Campo etiqueta="Contraseña" type="password" maxLength={64} autoComplete="new-password" value={nueva} onChange={(e) => setNueva(e.target.value)} error={errores.nuevaContrasena} />
          <Campo etiqueta="Confirmación de contraseña" type="password" maxLength={64} autoComplete="new-password" value={confirmacion} onChange={(e) => setConfirmacion(e.target.value)} error={errores.confirmacion} />
          <ErrorGeneral texto={error} />
          {botonesRegistro("Confirmar")}
        </form>
      )}

      {vista === "resultado" && resultado && (
        <ResultadoAcceso
          texto={resultado.texto}
          exito={resultado.exito}
          onAceptar={() => {
            setResultado(null);
            irA("ingreso");
          }}
        />
      )}
    </PantallaAcceso>
  );
}
