package utnopina.persistencia.jpa;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import org.springframework.orm.jpa.SharedEntityManagerCreator;
import utnopina.persistencia.dao.AdministradorDAO;
import utnopina.persistencia.dao.AlumnoDAO;
import utnopina.persistencia.dao.AsignacionDocenteDAO;
import utnopina.persistencia.dao.CarreraDAO;
import utnopina.persistencia.dao.CarreraMateriaDAO;
import utnopina.persistencia.dao.DAOFactory;
import utnopina.persistencia.dao.DocenteDAO;
import utnopina.persistencia.dao.MateriaDAO;
import utnopina.persistencia.dao.MateriaEnCursoDAO;
import utnopina.persistencia.dao.OpinionDAO;
import utnopina.persistencia.dao.PreguntaDAO;
import utnopina.persistencia.dao.TokenDAO;

/**
 * Fábrica concreta de DAO para JPA/Hibernate sobre PostgreSQL (Abstract Factory, hoja 4).
 *
 * <p>Crea un {@link EntityManager} compartido a partir de la {@link EntityManagerFactory}: cada
 * operación usa el contexto de persistencia de la transacción activa del hilo, por lo que los DAO
 * no tienen estado y pueden reutilizarse.</p>
 */
public class DAOFactoryJPA extends DAOFactory {

    private final EntityManagerFactory emf;

    private final AlumnoDAO alumnoDAO;
    private final AdministradorDAO administradorDAO;
    private final CarreraDAO carreraDAO;
    private final MateriaDAO materiaDAO;
    private final DocenteDAO docenteDAO;
    private final CarreraMateriaDAO carreraMateriaDAO;
    private final AsignacionDocenteDAO asignacionDocenteDAO;
    private final MateriaEnCursoDAO materiaEnCursoDAO;
    private final OpinionDAO opinionDAO;
    private final PreguntaDAO preguntaDAO;
    private final TokenDAO tokenDAO;

    /**
     * Crea la familia completa de DAO JPA.
     *
     * @param emf fábrica de administradores de entidades
     */
    public DAOFactoryJPA(EntityManagerFactory emf) {
        this.emf = emf;
        EntityManager em = SharedEntityManagerCreator.createSharedEntityManager(emf);
        this.alumnoDAO = new AlumnoDAOJPA(em);
        this.administradorDAO = new AdministradorDAOJPA(em);
        this.carreraDAO = new CarreraDAOJPA(em);
        this.materiaDAO = new MateriaDAOJPA(em);
        this.docenteDAO = new DocenteDAOJPA(em);
        this.carreraMateriaDAO = new CarreraMateriaDAOJPA(em);
        this.asignacionDocenteDAO = new AsignacionDocenteDAOJPA(em);
        this.materiaEnCursoDAO = new MateriaEnCursoDAOJPA(em);
        this.opinionDAO = new OpinionDAOJPA(em);
        this.preguntaDAO = new PreguntaDAOJPA(em);
        this.tokenDAO = new TokenDAOJPA(em);
    }

    /** @return fábrica de administradores de entidades */
    public EntityManagerFactory getEmf() {
        return emf;
    }

    @Override
    public AlumnoDAO getAlumnoDAO() {
        return alumnoDAO;
    }

    @Override
    public AdministradorDAO getAdministradorDAO() {
        return administradorDAO;
    }

    @Override
    public CarreraDAO getCarreraDAO() {
        return carreraDAO;
    }

    @Override
    public MateriaDAO getMateriaDAO() {
        return materiaDAO;
    }

    @Override
    public DocenteDAO getDocenteDAO() {
        return docenteDAO;
    }

    @Override
    public CarreraMateriaDAO getCarreraMateriaDAO() {
        return carreraMateriaDAO;
    }

    @Override
    public AsignacionDocenteDAO getAsignacionDocenteDAO() {
        return asignacionDocenteDAO;
    }

    @Override
    public MateriaEnCursoDAO getMateriaEnCursoDAO() {
        return materiaEnCursoDAO;
    }

    @Override
    public OpinionDAO getOpinionDAO() {
        return opinionDAO;
    }

    @Override
    public PreguntaDAO getPreguntaDAO() {
        return preguntaDAO;
    }

    @Override
    public TokenDAO getTokenDAO() {
        return tokenDAO;
    }
}
