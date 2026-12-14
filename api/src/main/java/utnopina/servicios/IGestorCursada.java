package utnopina.servicios;

import java.util.List;
import utnopina.dto.AlumnoDTO;
import utnopina.dto.MateriaEnCursoDTO;

/** Materias en curso de los alumnos: CU32 y CU33. */
public interface IGestorCursada {

    /**
     * CU32 y CU33, paso 5: busca un alumno activo por legajo. El DTO lleva solo sus carreras <b>activas</b>, que
     * son las que ofrece CU32 en el paso 6.
     *
     * @param legajo legajo del alumno
     * @return el alumno
     * @throws ReglaNegocioException 400 si el legajo no cumple el formato
     * @throws NoEncontradoException si no hay un alumno activo con ese legajo (alt. 5.1)
     */
    AlumnoDTO buscarAlumnoActivo(Integer legajo);

    /**
     * CU32: registra una materia activa de una carrera activa del alumno como en curso.
     *
     * @param m legajo, carrera y materia
     * @throws ReglaNegocioException 400 si falta un campo; 409 si ya está en curso (alt. 10.1); 422 si la carrera o
     *                               la materia no están disponibles para el alumno
     * @throws NoEncontradoException si no hay un alumno activo con ese legajo
     */
    void registrarMateriaEnCurso(MateriaEnCursoDTO m);

    /**
     * CU33, paso 6: materias en curso de un alumno activo, por carrera y materia.
     *
     * @param legajo legajo del alumno
     * @return sus materias en curso
     * @throws NoEncontradoException si no hay un alumno activo con ese legajo
     * @throws ReglaNegocioException 422 si no tiene materias en curso (alt. 6.1)
     */
    List<MateriaEnCursoDTO> listarMateriasEnCurso(Integer legajo);

    /**
     * CU33: quita una materia en curso. Las opiniones del alumno no cambian.
     *
     * @param idMateriaEnCurso id del registro
     * @throws NoEncontradoException si no existe
     */
    void quitarMateriaEnCurso(Long idMateriaEnCurso);
}
