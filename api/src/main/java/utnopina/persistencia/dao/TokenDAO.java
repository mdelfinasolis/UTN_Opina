package utnopina.persistencia.dao;

import utnopina.dominio.TokenUnSoloUso;

import java.util.Optional;

/**
 * Acceso a datos de los tokens de un solo uso ({@code T = TokenUnSoloUso, ID = Long}).
 */
public interface TokenDAO extends GenericDAO<TokenUnSoloUso, Long> {

    /**
     * Busca un token por su valor (único).
     *
     * @param valor código o token del enlace
     * @return el token, o vacío
     */
    Optional<TokenUnSoloUso> buscarPorValor(String valor);

    /**
     * Marca como usados todos los tokens todavía no usados del alumno, para que solo valga el último emitido.
     *
     * @param legajo alumno
     */
    void invalidarVigentes(Integer legajo);

    /**
     * Busca el último token emitido al alumno de un tipo dado (cambio al diseño D4, para CU01).
     *
     * @param legajo alumno
     * @param tipo   {@code CODIGO_VERIFICACION} o {@code ENLACE_RECUPERACION}
     * @return el último token de ese tipo, o vacío
     */
    Optional<TokenUnSoloUso> buscarUltimoPorAlumno(Integer legajo, String tipo);
}
