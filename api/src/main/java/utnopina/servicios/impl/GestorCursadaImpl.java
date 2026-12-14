package utnopina.servicios.impl;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import utnopina.dominio.Alumno;
import utnopina.dominio.Carrera;
import utnopina.dominio.CarreraMateria;
import utnopina.dominio.MateriaEnCurso;
import utnopina.dto.AlumnoDTO;
import utnopina.dto.MateriaEnCursoDTO;
import utnopina.persistencia.dao.AlumnoDAO;
import utnopina.persistencia.dao.CarreraMateriaDAO;
import utnopina.persistencia.dao.DAOFactory;
import utnopina.persistencia.dao.MateriaEnCursoDAO;
import utnopina.servicios.IGestorCursada;
import utnopina.servicios.Mensajes;
import utnopina.servicios.NoEncontradoException;
import utnopina.servicios.ReglaNegocioException;
import utnopina.servicios.TipoError;

/**
 * Controlador GRASP de las materias en curso: CU32 y CU33.
 *
 * <p>Una materia en curso pertenece a una carrera activa del alumno y es una materia activa de esa carrera.
 * Quitarla no cambia las opiniones del alumno.</p>
 */
@Service
@DependsOn("configuracionPersistencia")
@Transactional(readOnly = true)
public class GestorCursadaImpl implements IGestorCursada {

    private final AlumnoDAO alumnoDAO;
    private final MateriaEnCursoDAO materiaEnCursoDAO;
    private final CarreraMateriaDAO carreraMateriaDAO;
    private final Clock reloj;

    /**
     * Crea el gestor con los DAO de {@link DAOFactory#getInstancia()}.
     *
     * @param reloj reloj de la aplicación (fecha de registro)
     */
    public GestorCursadaImpl(Clock reloj) {
        DAOFactory fabrica = DAOFactory.getInstancia();
        this.alumnoDAO = fabrica.getAlumnoDAO();
        this.materiaEnCursoDAO = fabrica.getMateriaEnCursoDAO();
        this.carreraMateriaDAO = fabrica.getCarreraMateriaDAO();
        this.reloj = reloj;
    }

    @Override
    public AlumnoDTO buscarAlumnoActivo(Integer legajo) {
        Alumno alumno = alumnoActivo(legajo);
        return Conversores.alumno(alumno, alumno.getCarreras().stream()
                .filter(Carrera::estaActiva)
                .sorted(Conversores.alfabeticoPor(Carrera::getNombre))
                .toList());
    }

    @Override
    @Transactional
    public void registrarMateriaEnCurso(MateriaEnCursoDTO m) {
        new ValidadorCampos()
                .legajo("legajo", m.legajo())
                .obligatorio("idCarrera", m.idCarrera())
                .obligatorio("idMateria", m.idMateria())
                .lanzarSiHayErrores();
        Alumno alumno = alumnoActivo(m.legajo());
        boolean carreraDelAlumno = alumno.getCarreras().stream()
                .anyMatch(c -> c.getId().equals(m.idCarrera()) && c.estaActiva());
        if (!carreraDelAlumno) {
            throw new ReglaNegocioException(TipoError.REGLA, Mensajes.CARRERA_NO_DEL_ALUMNO);
        }
        CarreraMateria cm = carreraMateriaDAO.buscar(m.idCarrera(), m.idMateria())
                .filter(CarreraMateria::estaVigente)
                .orElseThrow(() -> new ReglaNegocioException(TipoError.REGLA, Mensajes.MATERIA_NO_DISPONIBLE));
        if (materiaEnCursoDAO.existe(alumno.getLegajo(), cm.getId())) {
            throw new ReglaNegocioException(TipoError.CONFLICTO, Mensajes.MATERIA_YA_EN_CURSO);
        }
        materiaEnCursoDAO.guardar(new MateriaEnCurso(alumno, cm, LocalDate.now(reloj)));
    }

    @Override
    public List<MateriaEnCursoDTO> listarMateriasEnCurso(Integer legajo) {
        Alumno alumno = alumnoActivo(legajo);
        // El DAO las ordena por carrera y por materia (collation en español).
        List<MateriaEnCursoDTO> materias = materiaEnCursoDAO.listarPorAlumno(alumno.getLegajo()).stream()
                .map(Conversores::materiaEnCurso)
                .toList();
        if (materias.isEmpty()) {
            throw new ReglaNegocioException(TipoError.REGLA, Mensajes.ALUMNO_SIN_MATERIAS_EN_CURSO);
        }
        return materias;
    }

    @Override
    @Transactional
    public void quitarMateriaEnCurso(Long idMateriaEnCurso) {
        materiaEnCursoDAO.eliminar(Optional.ofNullable(idMateriaEnCurso).flatMap(materiaEnCursoDAO::buscarPorId)
                .orElseThrow(() -> new NoEncontradoException(Mensajes.MATERIA_EN_CURSO_NO_ENCONTRADA)));
    }

    private Alumno alumnoActivo(Integer legajo) {
        new ValidadorCampos().legajo("legajo", legajo).lanzarSiHayErrores();
        return alumnoDAO.buscarPorId(legajo)
                .filter(Alumno::estaActivo)
                .orElseThrow(() -> new NoEncontradoException(Mensajes.ALUMNO_ACTIVO_NO_ENCONTRADO_LEGAJO));
    }
}
