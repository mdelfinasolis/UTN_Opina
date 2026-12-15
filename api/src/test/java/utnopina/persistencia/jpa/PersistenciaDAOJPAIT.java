package utnopina.persistencia.jpa;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import utnopina.dominio.Alumno;
import utnopina.dominio.AsignacionDocente;
import utnopina.dominio.Carrera;
import utnopina.dominio.CarreraMateria;
import utnopina.dominio.CodigoVerificacion;
import utnopina.dominio.Docente;
import utnopina.dominio.EnlaceRecuperacion;
import utnopina.dominio.Materia;
import utnopina.dominio.MateriaEnCurso;
import utnopina.dominio.Opinion;
import utnopina.dominio.Pregunta;
import utnopina.dominio.Respuesta;
import utnopina.dominio.RespuestaPuntuada;
import utnopina.dominio.RespuestaSiNo;
import utnopina.dominio.TipoPregunta;
import utnopina.dominio.TokenUnSoloUso;
import utnopina.dto.FiltroAlumnoDTO;
import utnopina.dto.FiltroCatalogoDTO;
import utnopina.persistencia.dao.DAOFactory;

/**
 * Prueba de integración de los DAO JPA contra la base PostgreSQL de desarrollo.
 * Ejecuta cada consulta JPQL al menos una vez (los errores de JPQL solo aparecen al ejecutarlas)
 * y deshace todo al terminar. No forma parte de {@code mvn test}; se corre con
 * {@code ./mvnw test -Dtest=PersistenciaDAOJPAIT} con la base levantada.
 */
@SpringBootTest
@Transactional
class PersistenciaDAOJPAIT {

    @Autowired
    private ConfiguracionPersistencia configuracion;

    @PersistenceContext
    private EntityManager em;

    private DAOFactory f;
    private Carrera carrera;
    private Materia materia;
    private Docente docente;
    private Alumno alumno;
    private CarreraMateria cm;

    @BeforeEach
    void crearDatos() {
        f = DAOFactory.getInstancia();
        carrera = f.getCarreraDAO().guardar(new Carrera("Ingeniería de Prueba"));
        materia = f.getMateriaDAO().guardar(new Materia("Álgebra de Prueba", null));
        docente = f.getDocenteDAO().guardar(new Docente("90000001", "Ana", "Ñúñez"));
        alumno = new Alumno(90001, "90000002", "Juan", "Pérez", "juan.perez.prueba@frsf.utn.edu.ar");
        alumno.agregarCarrera(carrera);
        alumno = f.getAlumnoDAO().guardar(alumno);
        cm = f.getCarreraMateriaDAO().guardar(new CarreraMateria(carrera, materia, 2));
        f.getAsignacionDocenteDAO().guardar(new AsignacionDocente(docente, cm, LocalDate.now()));
        em.flush();
    }

    @Test
    void consultasDeCatalogo() {
        assertThat(f.getCarreraDAO().buscarActivaPorNombre("Ingeniería de Prueba")).contains(carrera);
        assertThat(f.getCarreraDAO().listarActivas()).contains(carrera);
        assertThat(f.getCarreraDAO().listar()).contains(carrera);
        assertThat(f.getMateriaDAO().buscarActivaPorNombre("Álgebra de Prueba")).contains(materia);
        assertThat(f.getMateriaDAO().listarActivas()).contains(materia);
        assertThat(f.getDocenteDAO().listarActivos()).contains(docente);

        FiltroCatalogoDTO filtro = new FiltroCatalogoDTO();
        filtro.setTexto("de prueba");
        filtro.setEstado("ACTIVO");
        assertThat(f.getCarreraDAO().buscar(filtro)).containsExactly(carrera);
        assertThat(f.getMateriaDAO().buscar(filtro)).containsExactly(materia);
        filtro.setIdCarrera(carrera.getId());
        assertThat(f.getMateriaDAO().buscar(filtro)).containsExactly(materia);

        FiltroCatalogoDTO porDocente = new FiltroCatalogoDTO();
        porDocente.setTexto("ñúñ");
        assertThat(f.getDocenteDAO().buscar(porDocente)).containsExactly(docente);
        porDocente.setTexto(null);
        porDocente.setDni("90000001");
        assertThat(f.getDocenteDAO().buscar(porDocente)).containsExactly(docente);

        FiltroCatalogoDTO comodin = new FiltroCatalogoDTO();
        comodin.setTexto("%");
        assertThat(f.getCarreraDAO().buscar(comodin)).doesNotContain(carrera);
    }

    @Test
    void consultasDeAlumnos() {
        assertThat(f.getAlumnoDAO().buscarPorDni("90000002")).contains(alumno);
        assertThat(f.getAlumnoDAO().buscarPorCorreo("juan.perez.prueba@frsf.utn.edu.ar")).contains(alumno);
        FiltroAlumnoDTO filtro = new FiltroAlumnoDTO();
        filtro.setApellido("pérez");
        filtro.setIdCarrera(carrera.getId());
        filtro.setEstado("ACTIVO");
        assertThat(f.getAlumnoDAO().buscar(filtro)).containsExactly(alumno);
        assertThat(f.getAlumnoDAO().contar(filtro)).isEqualTo(1);
        assertThat(f.getAdministradorDAO().buscarPorNombreUsuario("no-existe")).isEmpty();
    }

    @Test
    void planDeEstudioYAsignaciones() {
        assertThat(f.getCarreraMateriaDAO().buscar(carrera.getId(), materia.getId())).contains(cm);
        assertThat(f.getCarreraMateriaDAO().listarPorCarrera(carrera.getId())).containsExactly(cm);
        Long c = carrera.getId();
        Long m = materia.getId();
        AsignacionDocente activa = f.getAsignacionDocenteDAO().buscarActiva("90000001", c, m).orElseThrow();
        assertThat(f.getAsignacionDocenteDAO().listarActivas(c, m)).containsExactly(activa);
        assertThat(f.getAsignacionDocenteDAO().listarActivasPorDocente("90000001")).containsExactly(activa);

        activa.desactivar();
        f.getAsignacionDocenteDAO().actualizar(activa);
        // Las altas con IDENTITY se insertan en el acto: la baja tiene que llegar antes a la base.
        em.flush();
        f.getAsignacionDocenteDAO().guardar(new AsignacionDocente(docente, cm, LocalDate.now()));
        em.flush();
        assertThat(f.getAsignacionDocenteDAO().listarPorCarreraMateria(c, m)).hasSize(2);
        assertThat(f.getAsignacionDocenteDAO().listarActivas(c, m)).hasSize(1);
    }

    @Test
    void materiasEnCurso() {
        MateriaEnCursoDAOJPA dao = (MateriaEnCursoDAOJPA) f.getMateriaEnCursoDAO();
        dao.guardar(new MateriaEnCurso(alumno, cm, LocalDate.now()));
        em.flush();
        assertThat(dao.existe(90001, cm.getId())).isTrue();
        assertThat(dao.listarPorAlumno(90001)).hasSize(1);
        dao.eliminarPorAlumnoYCarrera(90001, carrera.getId());
        assertThat(dao.existe(90001, cm.getId())).isFalse();

        MateriaEnCurso otra = dao.guardar(new MateriaEnCurso(alumno, cm, LocalDate.now()));
        em.flush();
        dao.eliminar(otra);
        em.flush();
        assertThat(dao.listarPorAlumno(90001)).isEmpty();
        dao.guardar(new MateriaEnCurso(alumno, cm, LocalDate.now()));
        em.flush();
        dao.eliminarPorAlumno(90001);
        assertThat(dao.listarPorAlumno(90001)).isEmpty();
    }

    @Test
    void opinionesYPreguntas() {
        List<Pregunta> preguntas = f.getPreguntaDAO().listarOrdenadas();
        if (preguntas.size() < Opinion.CANTIDAD_PREGUNTAS) {
            // Base sin seed: crea un cuestionario mínimo dentro de la transacción.
            preguntas = new ArrayList<>();
            for (int i = 1; i <= Opinion.CANTIDAD_PREGUNTAS; i++) {
                TipoPregunta tipo = i <= 2 ? TipoPregunta.SI_NO : TipoPregunta.PUNTUACION;
                preguntas.add(f.getPreguntaDAO().guardar(new Pregunta(i, "Pregunta " + i, tipo, null)));
            }
            em.flush();
            preguntas = f.getPreguntaDAO().listarOrdenadas();
        }
        List<Respuesta> respuestas = preguntas.stream()
                .<Respuesta>map(p -> p.getTipo() == TipoPregunta.SI_NO ? new RespuestaSiNo(p, true) : new RespuestaPuntuada(p, 4))
                .toList();
        Opinion opinion = f.getOpinionDAO().guardar(new Opinion(alumno, docente, cm, LocalDateTime.now(), respuestas));
        em.flush();
        em.clear();

        Long c = carrera.getId();
        Long m = materia.getId();
        assertThat(f.getOpinionDAO().existe(90001, "90000001", c, m)).isTrue();
        assertThat(f.getOpinionDAO().contarPorCombinacion("90000001", c, m)).isEqualTo(1);
        List<Opinion> leidas = f.getOpinionDAO().listarPorCombinacion("90000001", c, m);
        assertThat(leidas).hasSize(1);
        assertThat(leidas.get(0).getRespuestas()).hasSize(Opinion.CANTIDAD_PREGUNTAS)
                .anyMatch(r -> r instanceof RespuestaSiNo).anyMatch(r -> r instanceof RespuestaPuntuada);
        assertThat(f.getOpinionDAO().listarPorAlumno(90001)).extracting(Opinion::getId).containsExactly(opinion.getId());
    }

    @Test
    void tokens() {
        LocalDateTime ahora = LocalDateTime.now();
        f.getTokenDAO().guardar(new CodigoVerificacion(alumno, "654321", ahora.minusMinutes(1)));
        f.getTokenDAO().guardar(new EnlaceRecuperacion(alumno, "enlace-de-prueba", ahora));
        em.flush();
        assertThat(f.getTokenDAO().buscarPorValor("654321")).get().isInstanceOf(CodigoVerificacion.class);
        assertThat(f.getTokenDAO().buscarUltimoPorAlumno(90001, CodigoVerificacion.TIPO))
                .get().extracting(TokenUnSoloUso::getValor).isEqualTo("654321");
        f.getTokenDAO().invalidarVigentes(90001);
        em.clear();
        assertThat(f.getTokenDAO().buscarPorValor("654321")).get()
                .matches(t -> !t.estaVigente(LocalDateTime.now()));
    }

    @Test
    void laBaseRechazaDosAsignacionesActivas() {
        assertThat(configuracion).isNotNull();
        assertThatThrownBy(() -> {
            f.getAsignacionDocenteDAO().guardar(new AsignacionDocente(docente, cm, LocalDate.now()));
            em.flush();
        }).hasMessageContaining("ux_asignacion_activa");
    }
}
