package utnopina.servicios;

import utnopina.dto.AlumnoDTO;
import utnopina.dto.FiltroAlumnoDTO;
import utnopina.dto.PaginaDTO;

/** Administración de alumnos: CU14, CU15, CU16, CU17 y CU38. */
public interface IGestorAlumno {

    /**
     * CU14: busca alumnos por legajo, DNI, apellido, carrera y estado, de a 10 por página.
     *
     * @param f criterios de búsqueda; los vacíos no filtran
     * @return la página pedida, ordenada por apellido y nombre
     */
    PaginaDTO<AlumnoDTO> buscar(FiltroAlumnoDTO f);

    /**
     * CU15: registra un alumno activo con la cuenta pendiente de activación.
     *
     * @param a datos del alumno y sus carreras activas
     * @throws ReglaNegocioException 400 si algún campo no cumple el formato; 409 si el legajo, el DNI o el correo
     *                               ya están registrados
     */
    void darDeAlta(AlumnoDTO a);

    /**
     * CU16: modifica nombre, apellido, correo y carreras de un alumno activo. Si se quita una carrera activa, se
     * quitan también sus materias en curso de esa carrera; las carreras inactivas del alumno se conservan.
     *
     * @param a datos nuevos; identifica al alumno por {@code legajo}
     * @throws NoEncontradoException si el alumno no existe
     * @throws ReglaNegocioException 400 por formato; 409 si el correo es de otro alumno; 422 si está inactivo
     */
    void modificar(AlumnoDTO a);

    /**
     * CU17: desactiva al alumno, quita sus materias en curso y cierra sus sesiones. Sus opiniones se conservan.
     *
     * @param legajo legajo del alumno
     * @throws NoEncontradoException si el alumno no existe
     * @throws ReglaNegocioException 422 si ya está inactivo
     */
    void desactivar(Integer legajo);

    /**
     * CU38: reactiva al alumno. Conserva su cuenta, sus carreras y sus opiniones.
     *
     * @param legajo legajo del alumno
     * @throws NoEncontradoException si el alumno no existe
     * @throws ReglaNegocioException 422 si ya está activo
     */
    void reactivar(Integer legajo);
}
