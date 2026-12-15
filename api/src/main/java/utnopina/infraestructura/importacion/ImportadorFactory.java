package utnopina.infraestructura.importacion;

import org.springframework.stereotype.Component;
import utnopina.servicios.IGestorAlumno;
import utnopina.servicios.IGestorAsignacion;
import utnopina.servicios.IGestorCarrera;
import utnopina.servicios.IGestorCursada;
import utnopina.servicios.IGestorDocente;
import utnopina.servicios.IGestorMateria;
import utnopina.servicios.IGestorPlanEstudio;

/**
 * «Factory Method»: crea el importador del tipo de datos elegido. Cada importador recibe el gestor de la carga
 * individual correspondiente (los proxies transaccionales de Spring), así cada fila se registra en su propia
 * transacción.
 */
@Component
public class ImportadorFactory {

    private final IGestorAlumno gestorAlumno;
    private final IGestorCarrera gestorCarrera;
    private final IGestorMateria gestorMateria;
    private final IGestorDocente gestorDocente;
    private final IGestorPlanEstudio gestorPlanEstudio;
    private final IGestorCursada gestorCursada;
    private final IGestorAsignacion gestorAsignacion;

    /**
     * @param gestorAlumno      CU15
     * @param gestorCarrera     CU19
     * @param gestorMateria     CU23
     * @param gestorDocente     CU27
     * @param gestorPlanEstudio CU30
     * @param gestorCursada     CU32
     * @param gestorAsignacion  CU34
     */
    public ImportadorFactory(IGestorAlumno gestorAlumno, IGestorCarrera gestorCarrera, IGestorMateria gestorMateria,
                             IGestorDocente gestorDocente, IGestorPlanEstudio gestorPlanEstudio,
                             IGestorCursada gestorCursada, IGestorAsignacion gestorAsignacion) {
        this.gestorAlumno = gestorAlumno;
        this.gestorCarrera = gestorCarrera;
        this.gestorMateria = gestorMateria;
        this.gestorDocente = gestorDocente;
        this.gestorPlanEstudio = gestorPlanEstudio;
        this.gestorCursada = gestorCursada;
        this.gestorAsignacion = gestorAsignacion;
    }

    /**
     * @param tipo tipo de datos
     * @return el importador que corresponde
     */
    public ImportadorDatos crear(TipoImportacion tipo) {
        return switch (tipo) {
            case ALUMNOS -> new ImportadorAlumnos(gestorAlumno);
            case CARRERAS -> new ImportadorCarreras(gestorCarrera);
            case MATERIAS -> new ImportadorMaterias(gestorMateria);
            case DOCENTES -> new ImportadorDocentes(gestorDocente);
            case ASOCIACIONES -> new ImportadorAsociaciones(gestorPlanEstudio);
            case MATERIAS_EN_CURSO -> new ImportadorMateriasEnCurso(gestorCursada);
            case ASIGNACIONES -> new ImportadorAsignaciones(gestorAsignacion);
        };
    }
}
