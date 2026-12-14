package utnopina.servicios;

import java.util.List;
import utnopina.dto.AsignacionDTO;

/** Asignaciones de docentes a materias de una carrera: CU34 y CU35. */
public interface IGestorAsignacion {

    /**
     * CU34: registra una asignación activa de un docente activo a una materia activa de una carrera activa. Si
     * hubo una asignación anterior desactivada, se registra una nueva.
     *
     * @param a docente, carrera y materia
     * @throws ReglaNegocioException 400 si falta un campo; 409 si ya tiene una asignación activa (alt. 7.1); 422 si
     *                               el docente está inactivo o la materia no es una materia activa de la carrera
     * @throws NoEncontradoException si el docente no existe
     */
    void asignar(AsignacionDTO a);

    /**
     * CU35, paso 6: asignaciones activas de una materia en una carrera, por apellido y nombre del docente.
     *
     * @param idCarrera id de la carrera
     * @param idMateria id de la materia
     * @return las asignaciones activas
     * @throws ReglaNegocioException 422 si no hay ninguna (alt. 6.1)
     */
    List<AsignacionDTO> listarActivas(Long idCarrera, Long idMateria);

    /**
     * CU35: desactiva una asignación, con la fecha de baja de hoy. No puede reactivarse.
     *
     * @param idAsignacion id de la asignación
     * @throws NoEncontradoException si no existe
     * @throws ReglaNegocioException 422 si ya está inactiva
     */
    void desactivar(Long idAsignacion);
}
