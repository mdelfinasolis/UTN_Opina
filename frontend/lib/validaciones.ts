import { MENSAJES } from "./mensajes";

/**
 * Validación en el cliente con las mismas reglas y los mismos textos que la API (`ValidadorCampos`,
 * `ValidadorContrasena` y `Formatos`). Evita viajes innecesarios, pero la API vuelve a validar todo.
 */

/** Errores por campo, en el orden del formulario. */
export type Errores = Record<string, string>;

const SOLO_LETRAS_Y_ESPACIOS = /^\p{L}+( \p{L}+)*$/u;
const CORREO_INSTITUCIONAL = /^[^@\s]+@frsf\.utn\.edu\.ar$/i;

/** Quita espacios de los extremos y deja uno solo entre palabras (decisión 29). */
export function normalizar(texto: string): string {
  return texto.trim().replace(/\s+/g, " ");
}

/**
 * Validador fluido: acumula un error por campo (el primero que encuentra) en el orden en que se llama.
 */
export class Validador {
  private readonly errores: Errores = {};

  private agregar(campo: string, mensaje: string): this {
    if (!(campo in this.errores)) {
      this.errores[campo] = mensaje;
    }
    return this;
  }

  /** Campo obligatorio. */
  obligatorio(campo: string, valor: string | number | null | undefined | unknown[]): this {
    const vacio =
      valor === null ||
      valor === undefined ||
      (typeof valor === "string" && valor.trim() === "") ||
      (Array.isArray(valor) && valor.length === 0);
    return vacio ? this.agregar(campo, MENSAJES.OBLIGATORIO) : this;
  }

  /** Agrega el error si el valor no vacío no cumple la condición. */
  cumple(campo: string, valor: string, condicion: (v: string) => boolean, mensaje: string): this {
    return valor.trim() !== "" && !condicion(valor) ? this.agregar(campo, mensaje) : this;
  }

  /** Legajo: entero de 1 a 99999 (RF01). */
  legajo(campo: string, valor: string): this {
    return this.obligatorio(campo, valor).cumple(
      campo,
      valor,
      (v) => /^[0-9]{1,5}$/.test(v.trim()) && Number(v) >= 1,
      MENSAJES.FORMATO_LEGAJO,
    );
  }

  /** DNI: 8 dígitos sin puntos. */
  dni(campo: string, valor: string): this {
    return this.obligatorio(campo, valor).cumple(campo, valor, (v) => /^[0-9]{8}$/.test(v.trim()), MENSAJES.FORMATO_DNI);
  }

  /** Correo institucional @frsf.utn.edu.ar de hasta 100 caracteres. */
  correo(campo: string, valor: string): this {
    return this.obligatorio(campo, valor).cumple(
      campo,
      valor,
      (v) => v.trim().length <= 100 && CORREO_INSTITUCIONAL.test(v.trim()),
      MENSAJES.FORMATO_CORREO,
    );
  }

  /** Nombre o apellido: letras y espacios, hasta 100 caracteres. */
  nombrePersona(campo: string, valor: string): this {
    return this.obligatorio(campo, valor).cumple(
      campo,
      valor,
      (v) => normalizar(v).length <= 100 && SOLO_LETRAS_Y_ESPACIOS.test(normalizar(v)),
      MENSAJES.FORMATO_NOMBRE_PERSONA,
    );
  }

  /** Texto obligatorio con largo máximo (nombres de carrera y materia: 150). */
  texto(campo: string, valor: string, maximo: number, mensaje: string): this {
    return this.obligatorio(campo, valor).cumple(campo, valor, (v) => normalizar(v).length <= maximo, mensaje);
  }

  /** Texto opcional con largo máximo (descripción: 500). */
  textoOpcional(campo: string, valor: string, maximo: number, mensaje: string): this {
    return this.cumple(campo, valor, (v) => normalizar(v).length <= maximo, mensaje);
  }

  /** Código de verificación de 6 dígitos (CU01). */
  codigo(campo: string, valor: string): this {
    return this.obligatorio(campo, valor).cumple(campo, valor, (v) => /^[0-9]{6}$/.test(v), MENSAJES.FORMATO_CODIGO);
  }

  /** Contraseña nueva (RF02) y su confirmación. */
  contrasenaNueva(campo: string, valor: string, campoConfirmacion: string, confirmacion: string): this {
    this.obligatorio(campo, valor);
    if (valor !== "") {
      const fallas = fallasContrasena(valor);
      if (fallas.length > 0) {
        this.agregar(campo, fallas.join(" "));
      }
    }
    this.obligatorio(campoConfirmacion, confirmacion);
    if (confirmacion !== "" && valor !== confirmacion) {
      this.agregar(campoConfirmacion, MENSAJES.CONTRASENAS_NO_COINCIDEN);
    }
    return this;
  }

  /** @returns los errores acumulados */
  resultado(): Errores {
    return { ...this.errores };
  }
}

/**
 * Reglas de RF02, en el orden de `ValidadorContrasena`.
 *
 * @param contrasena contraseña propuesta
 * @returns los mensajes de las reglas que no cumple
 */
export function fallasContrasena(contrasena: string): string[] {
  const reglas: [boolean, string][] = [
    [contrasena.length >= 8 && contrasena.length <= 64, "Debe tener entre 8 y 64 caracteres."],
    [/\p{Lu}/u.test(contrasena), "Debe contener al menos una letra mayúscula."],
    [/\p{Ll}/u.test(contrasena), "Debe contener al menos una letra minúscula."],
    [/[0-9]/.test(contrasena), "Debe contener al menos un número."],
    [!/\s/u.test(contrasena), "No debe contener espacios."],
  ];
  return reglas.filter(([cumple]) => !cumple).map(([, mensaje]) => mensaje);
}

/** @returns true si no hay errores */
export function sinErrores(errores: Errores): boolean {
  return Object.keys(errores).length === 0;
}
