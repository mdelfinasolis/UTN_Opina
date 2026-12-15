package utnopina.persistencia.dao;

/**
 * Fábrica abstracta de DAO (patrones Singleton + Abstract Factory, hoja 4).
 *
 * <p>Las capas superiores dependen solo de las interfaces DAO y las obtienen con
 * {@code DAOFactory.getInstancia().getXDAO()}. Cambiar de motor de base de datos consiste en
 * registrar otra fábrica concreta.</p>
 */
public abstract class DAOFactory {

    private static volatile DAOFactory instancia;

    /** Solo las fábricas concretas pueden instanciarse. */
    protected DAOFactory() {
    }

    /**
     * Devuelve la única fábrica de DAO del sistema.
     *
     * @return la fábrica registrada
     * @throws IllegalStateException si todavía no se registró una fábrica concreta
     */
    public static DAOFactory getInstancia() {
        DAOFactory f = instancia;
        if (f == null) {
            throw new IllegalStateException("La fábrica de DAO no fue inicializada.");
        }
        return f;
    }

    /**
     * Registra la fábrica concreta. La invoca la configuración de persistencia al iniciar la aplicación;
     * los tests unitarios la usan para registrar una fábrica con DAO simulados.
     *
     * @param fabrica fábrica concreta
     */
    public static void establecerInstancia(DAOFactory fabrica) {
        instancia = fabrica;
    }

    /** @return DAO de alumnos */
    public abstract AlumnoDAO getAlumnoDAO();

    /** @return DAO de administradores */
    public abstract AdministradorDAO getAdministradorDAO();

    /** @return DAO de carreras */
    public abstract CarreraDAO getCarreraDAO();

    /** @return DAO de materias */
    public abstract MateriaDAO getMateriaDAO();

    /** @return DAO de docentes */
    public abstract DocenteDAO getDocenteDAO();

    /** @return DAO de asociaciones carrera-materia */
    public abstract CarreraMateriaDAO getCarreraMateriaDAO();

    /** @return DAO de asignaciones docentes */
    public abstract AsignacionDocenteDAO getAsignacionDocenteDAO();

    /** @return DAO de materias en curso */
    public abstract MateriaEnCursoDAO getMateriaEnCursoDAO();

    /** @return DAO de opiniones */
    public abstract OpinionDAO getOpinionDAO();

    /** @return DAO de preguntas */
    public abstract PreguntaDAO getPreguntaDAO();

    /** @return DAO de tokens de un solo uso */
    public abstract TokenDAO getTokenDAO();
}
