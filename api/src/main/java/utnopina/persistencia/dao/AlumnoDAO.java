package utnopina.persistencia.dao;

import utnopina.dominio.Alumno;
import utnopina.dto.FiltroAlumnoDTO;

import java.util.List;
import java.util.Optional;

/**
 * Acceso a datos de alumnos ({@code T = Alumno, ID = Integer (legajo)}).
 */
public interface AlumnoDAO extends GenericDAO<Alumno, Integer> {

    /**
     * Busca un alumno por DNI.
     *
     * @param dni DNI de 8 dígitos
     * @return el alumno, o vacío
     */
    Optional<Alumno> buscarPorDni(String dni);

    /**
     * Busca un alumno por correo institucional (sin distinguir mayúsculas).
     *
     * @param correo correo institucional
     * @return el alumno, o vacío
     */
    Optional<Alumno> buscarPorCorreo(String correo);

    /**
     * Busca la página pedida de alumnos que cumplen los criterios, ordenados por apellido y nombre.
     *
     * @param f criterios (todos opcionales) y número de página
     * @return hasta 10 alumnos
     */
    List<Alumno> buscar(FiltroAlumnoDTO f);

    /**
     * Cuenta los alumnos que cumplen los criterios.
     *
     * @param f criterios (todos opcionales)
     * @return cantidad total
     */
    long contar(FiltroAlumnoDTO f);
}
