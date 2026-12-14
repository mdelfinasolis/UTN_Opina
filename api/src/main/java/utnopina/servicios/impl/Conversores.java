package utnopina.servicios.impl;

import java.text.Collator;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import utnopina.dominio.Alumno;
import utnopina.dominio.AsignacionDocente;
import utnopina.dominio.Carrera;
import utnopina.dominio.CarreraMateria;
import utnopina.dominio.Docente;
import utnopina.dominio.Materia;
import utnopina.dominio.MateriaEnCurso;
import utnopina.dto.AlumnoDTO;
import utnopina.dto.AsignacionDTO;
import utnopina.dto.AsociacionCarreraMateriaDTO;
import utnopina.dto.CarreraDTO;
import utnopina.dto.DocenteDTO;
import utnopina.dto.MateriaDTO;
import utnopina.dto.MateriaEnCursoDTO;

/**
 * Conversión de entidades a DTO y orden alfabético en español, compartidos por los gestores.
 *
 * <p>Los listados que arma la base ya vienen ordenados con la collation es-AR. Este comparador ordena lo que se
 * arma en memoria (por ejemplo, las carreras de un alumno), con el mismo criterio (decisión 31).</p>
 */
public final class Conversores {

    private static final Collator COLLATOR = Collator.getInstance(Locale.of("es", "AR"));

    /** Orden alfabético en español, sin distinguir mayúsculas ni tildes en el primer nivel. */
    public static final Comparator<String> ALFABETICO = COLLATOR::compare;

    private Conversores() {
    }

    /**
     * Comparador alfabético por una propiedad de texto.
     *
     * @param clave propiedad a comparar
     * @param <T>   tipo de los elementos
     * @return el comparador
     */
    public static <T> Comparator<T> alfabeticoPor(Function<? super T, String> clave) {
        return Comparator.comparing(clave, ALFABETICO);
    }

    /**
     * @param c carrera
     * @return su DTO
     */
    public static CarreraDTO carrera(Carrera c) {
        return new CarreraDTO(c.getId(), c.getNombre(), c.getEstado().name());
    }

    /**
     * @param m        materia
     * @param carreras nombres de las carreras asociadas
     * @return su DTO
     */
    public static MateriaDTO materia(Materia m, List<String> carreras) {
        return new MateriaDTO(m.getId(), m.getNombre(), m.getDescripcion(), carreras, m.getEstado().name());
    }

    /**
     * @param d docente
     * @return su DTO
     */
    public static DocenteDTO docente(Docente d) {
        return new DocenteDTO(d.getDni(), d.getNombre(), d.getApellido(), d.getEstado().name());
    }

    /**
     * @param a        alumno
     * @param carreras carreras a informar, en el orden en que se muestran
     * @return su DTO
     */
    public static AlumnoDTO alumno(Alumno a, List<Carrera> carreras) {
        return new AlumnoDTO(a.getLegajo(), a.getDni(), a.getNombre(), a.getApellido(), a.getCorreoInstitucional(),
                carreras.stream().map(Carrera::getId).toList(),
                carreras.stream().map(Carrera::getNombre).toList(),
                a.getEstado().name());
    }

    /**
     * @param a alumno
     * @return su DTO con todas sus carreras, por nombre
     */
    public static AlumnoDTO alumno(Alumno a) {
        return alumno(a, a.getCarreras().stream().sorted(alfabeticoPor(Carrera::getNombre)).toList());
    }

    /**
     * @param m materia en curso
     * @return su DTO
     */
    public static MateriaEnCursoDTO materiaEnCurso(MateriaEnCurso m) {
        CarreraMateria cm = m.getCarreraMateria();
        return new MateriaEnCursoDTO(m.getId(), m.getAlumno().getLegajo(), cm.getCarrera().getId(),
                cm.getCarrera().getNombre(), cm.getMateria().getId(), cm.getMateria().getNombre());
    }

    /**
     * @param cm asociación carrera-materia
     * @return su DTO
     */
    public static AsociacionCarreraMateriaDTO asociacion(CarreraMateria cm) {
        return new AsociacionCarreraMateriaDTO(cm.getCarrera().getId(), cm.getMateria().getId(), cm.getAnioPlan(),
                cm.getMateria().getNombre(), cm.getMateria().estaActiva());
    }

    /**
     * @param a asignación
     * @return su DTO
     */
    public static AsignacionDTO asignacion(AsignacionDocente a) {
        CarreraMateria cm = a.getCarreraMateria();
        return new AsignacionDTO(a.getId(), a.getDocente().getDni(), a.getDocente().getApellidoYNombre(),
                cm.getCarrera().getId(), cm.getMateria().getId());
    }
}
