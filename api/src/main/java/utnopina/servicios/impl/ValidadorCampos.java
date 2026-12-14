package utnopina.servicios.impl;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import utnopina.dominio.CarreraMateria;
import utnopina.servicios.Mensajes;
import utnopina.servicios.ReglaNegocioException;

/**
 * Valida los campos de las cargas del administrador y junta un error por campo, en el orden del formulario
 * ("debajo de cada campo erróneo se muestra el formato requerido", paso 4 de las fichas de alta y modificación).
 *
 * <p>La validación vive en la capa de negocio, no en los controladores, para que la carga individual y la
 * importación (CU36) apliquen exactamente las mismas reglas. Uso típico:</p>
 * <pre>{@code
 * new ValidadorCampos()
 *         .dni("dni", d.dni())
 *         .nombrePersona("nombre", d.nombre())
 *         .lanzarSiHayErrores();
 * }</pre>
 */
public final class ValidadorCampos {

    /** Máximo de nombre y apellido de personas. */
    public static final int MAXIMO_NOMBRE_PERSONA = 100;
    /** Máximo del nombre de carreras y materias. */
    public static final int MAXIMO_NOMBRE_CATALOGO = 150;
    /** Máximo de la descripción de una materia. */
    public static final int MAXIMO_DESCRIPCION = 500;
    /** Máximo del correo institucional. */
    public static final int MAXIMO_CORREO = 100;

    private static final Pattern DNI = Pattern.compile("^[0-9]{8}$");
    private static final Pattern SOLO_LETRAS_Y_ESPACIOS = Pattern.compile("^\\p{L}+( \\p{L}+)*$");
    private static final Pattern CORREO = Pattern.compile("^[^@\\s]+@frsf\\.utn\\.edu\\.ar$", Pattern.CASE_INSENSITIVE);

    private final Map<String, String> errores = new LinkedHashMap<>();

    /**
     * Regla genérica: si el valor no cumple la condición, registra el mensaje (salvo que el campo ya tenga un error).
     *
     * @param campo     nombre del campo
     * @param valor     valor a evaluar
     * @param condicion condición que debe cumplir
     * @param mensaje   mensaje si no la cumple
     * @param <T>       tipo del valor
     * @return este validador
     */
    public <T> ValidadorCampos cumple(String campo, T valor, Predicate<? super T> condicion, String mensaje) {
        if (!errores.containsKey(campo) && !condicion.test(valor)) {
            errores.put(campo, mensaje);
        }
        return this;
    }

    /**
     * Campo obligatorio: no nulo, ni texto en blanco, ni colección vacía.
     *
     * @param campo nombre del campo
     * @param valor valor
     * @return este validador
     */
    public ValidadorCampos obligatorio(String campo, Object valor) {
        return cumple(campo, valor, ValidadorCampos::tieneValor, Mensajes.OBLIGATORIO);
    }

    /**
     * Legajo obligatorio de 1 a 99999.
     *
     * @param campo nombre del campo
     * @param legajo valor
     * @return este validador
     */
    public ValidadorCampos legajo(String campo, Integer legajo) {
        return obligatorio(campo, legajo)
                .cumple(campo, legajo, l -> l >= 1 && l <= 99999, Mensajes.FORMATO_LEGAJO);
    }

    /**
     * DNI obligatorio de 8 dígitos.
     *
     * @param campo nombre del campo
     * @param dni   valor
     * @return este validador
     */
    public ValidadorCampos dni(String campo, String dni) {
        return obligatorio(campo, dni)
                .cumple(campo, dni, d -> DNI.matcher(d.trim()).matches(), Mensajes.FORMATO_DNI);
    }

    /**
     * Nombre o apellido obligatorio: solo letras y espacios, hasta 100 caracteres.
     *
     * @param campo nombre del campo
     * @param texto valor
     * @return este validador
     */
    public ValidadorCampos nombrePersona(String campo, String texto) {
        return obligatorio(campo, texto)
                .cumple(campo, normalizar(texto), t -> t.length() <= MAXIMO_NOMBRE_PERSONA
                        && SOLO_LETRAS_Y_ESPACIOS.matcher(t).matches(), Mensajes.FORMATO_NOMBRE_PERSONA);
    }

    /**
     * Correo institucional obligatorio del dominio @frsf.utn.edu.ar, hasta 100 caracteres.
     *
     * @param campo  nombre del campo
     * @param correo valor
     * @return este validador
     */
    public ValidadorCampos correo(String campo, String correo) {
        return obligatorio(campo, correo)
                .cumple(campo, correo, c -> c.trim().length() <= MAXIMO_CORREO
                        && CORREO.matcher(c.trim()).matches(), Mensajes.FORMATO_CORREO);
    }

    /**
     * Texto obligatorio con largo máximo.
     *
     * @param campo   nombre del campo
     * @param texto   valor
     * @param maximo  largo máximo, sin los espacios sobrantes
     * @param mensaje mensaje si lo supera
     * @return este validador
     */
    public ValidadorCampos texto(String campo, String texto, int maximo, String mensaje) {
        return obligatorio(campo, texto).textoOpcional(campo, texto, maximo, mensaje);
    }

    /**
     * Texto opcional con largo máximo.
     *
     * @param campo   nombre del campo
     * @param texto   valor; nulo o en blanco es válido
     * @param maximo  largo máximo, sin los espacios sobrantes
     * @param mensaje mensaje si lo supera
     * @return este validador
     */
    public ValidadorCampos textoOpcional(String campo, String texto, int maximo, String mensaje) {
        return cumple(campo, texto, t -> t == null || normalizar(t).length() <= maximo, mensaje);
    }

    /**
     * Año del plan de estudios obligatorio, de 1 a 5. Cero se considera "sin completar".
     *
     * @param campo nombre del campo
     * @param anio  valor
     * @return este validador
     */
    public ValidadorCampos anioPlan(String campo, int anio) {
        return cumple(campo, anio, a -> a != 0, Mensajes.OBLIGATORIO)
                .cumple(campo, anio, a -> a >= 1 && a <= CarreraMateria.ANIO_MAXIMO, Mensajes.FORMATO_ANIO_PLAN);
    }

    /** @return {@code true} si se registró algún error */
    public boolean hayErrores() {
        return !errores.isEmpty();
    }

    /**
     * Termina la validación.
     *
     * @throws ReglaNegocioException 400 con un mensaje por campo, si hubo errores
     */
    public void lanzarSiHayErrores() {
        if (hayErrores()) {
            throw ReglaNegocioException.validacion(errores);
        }
    }

    /**
     * Quita los espacios sobrantes: al principio, al final y repetidos entre palabras.
     *
     * @param texto texto; puede ser nulo
     * @return el texto normalizado, o {@code null}
     */
    public static String normalizar(String texto) {
        return texto == null ? null : texto.trim().replaceAll("\\s+", " ");
    }

    /**
     * Texto opcional normalizado: en blanco equivale a no informado.
     *
     * @param texto texto; puede ser nulo
     * @return el texto normalizado, o {@code null} si queda vacío
     */
    public static String normalizarOpcional(String texto) {
        String normalizado = normalizar(texto);
        return normalizado == null || normalizado.isEmpty() ? null : normalizado;
    }

    private static boolean tieneValor(Object valor) {
        if (valor instanceof String s) {
            return !s.isBlank();
        }
        if (valor instanceof Collection<?> c) {
            return !c.isEmpty();
        }
        return valor != null;
    }
}
