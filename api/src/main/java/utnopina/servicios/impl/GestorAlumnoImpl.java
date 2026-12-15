package utnopina.servicios.impl;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import utnopina.dominio.Alumno;
import utnopina.dominio.Carrera;
import utnopina.dto.AlumnoDTO;
import utnopina.dto.FiltroAlumnoDTO;
import utnopina.dto.PaginaDTO;
import utnopina.infraestructura.seguridad.GestorSesion;
import utnopina.persistencia.dao.AlumnoDAO;
import utnopina.persistencia.dao.CarreraDAO;
import utnopina.persistencia.dao.DAOFactory;
import utnopina.persistencia.dao.MateriaEnCursoDAO;
import utnopina.servicios.IGestorAlumno;
import utnopina.servicios.Mensajes;
import utnopina.servicios.NoEncontradoException;
import utnopina.servicios.ReglaNegocioException;
import utnopina.servicios.TipoError;

/**
 * Controlador GRASP de la administración de alumnos: CU14 a CU17 y CU38.
 *
 * <p>El legajo y el DNI identifican al alumno y no se modifican. Al desactivarlo se quitan sus materias en curso
 * y se cierran sus sesiones abiertas (D25); sus opiniones se conservan siempre.</p>
 */
@Service
@DependsOn("configuracionPersistencia")
@Transactional(readOnly = true)
public class GestorAlumnoImpl implements IGestorAlumno {

    private final AlumnoDAO alumnoDAO;
    private final CarreraDAO carreraDAO;
    private final MateriaEnCursoDAO materiaEnCursoDAO;
    private final GestorSesion sesiones;

    /**
     * Crea el gestor con los DAO de {@link DAOFactory#getInstancia()}.
     *
     * @param sesiones sesiones abiertas, para cerrar las del alumno desactivado
     */
    public GestorAlumnoImpl(GestorSesion sesiones) {
        DAOFactory fabrica = DAOFactory.getInstancia();
        this.alumnoDAO = fabrica.getAlumnoDAO();
        this.carreraDAO = fabrica.getCarreraDAO();
        this.materiaEnCursoDAO = fabrica.getMateriaEnCursoDAO();
        this.sesiones = sesiones;
    }

    @Override
    public PaginaDTO<AlumnoDTO> buscar(FiltroAlumnoDTO f) {
        List<AlumnoDTO> elementos = alumnoDAO.buscar(f).stream().map(Conversores::alumno).toList();
        return new PaginaDTO<>(elementos, Math.max(f.getPagina(), 0), alumnoDAO.contar(f));
    }

    @Override
    @Transactional
    public void darDeAlta(AlumnoDTO a) {
        List<Carrera> carreras = carrerasActivas(a.idsCarreras());
        new ValidadorCampos()
                .legajo("legajo", a.legajo())
                .dni("dni", a.dni())
                .nombrePersona("nombre", a.nombre())
                .nombrePersona("apellido", a.apellido())
                .correo("correoInstitucional", a.correoInstitucional())
                .obligatorio("idsCarreras", a.idsCarreras())
                .cumple("idsCarreras", carreras, c -> c.size() == idsDistintos(a.idsCarreras()).size(),
                        Mensajes.CARRERAS_NO_DISPONIBLES)
                .lanzarSiHayErrores();
        String dni = a.dni().trim();
        String correo = correo(a.correoInstitucional());
        if (alumnoDAO.buscarPorId(a.legajo()).isPresent() || alumnoDAO.buscarPorDni(dni).isPresent()
                || alumnoDAO.buscarPorCorreo(correo).isPresent()) {
            throw new ReglaNegocioException(TipoError.CONFLICTO, Mensajes.ALUMNO_EXISTENTE);
        }
        Alumno alumno = new Alumno(a.legajo(), dni, ValidadorCampos.normalizar(a.nombre()),
                ValidadorCampos.normalizar(a.apellido()), correo);
        carreras.forEach(alumno::agregarCarrera);
        alumnoDAO.guardar(alumno);
    }

    @Override
    @Transactional
    public void modificar(AlumnoDTO a) {
        Alumno alumno = activo(a.legajo());
        Set<Long> actuales = alumno.getCarreras().stream().map(Carrera::getId).collect(Collectors.toSet());
        Set<Long> pedidas = idsDistintos(a.idsCarreras());
        List<Carrera> encontradas = pedidas.stream().map(carreraDAO::buscarPorId).flatMap(Optional::stream).toList();
        List<Carrera> activas = encontradas.stream().filter(Carrera::estaActiva).toList();
        // Una carrera pedida es válida si está activa, o si es una carrera inactiva que el alumno ya tiene.
        boolean todasValidas = encontradas.size() == pedidas.size() && encontradas.stream()
                .allMatch(c -> c.estaActiva() || actuales.contains(c.getId()));
        new ValidadorCampos()
                .nombrePersona("nombre", a.nombre())
                .nombrePersona("apellido", a.apellido())
                .correo("correoInstitucional", a.correoInstitucional())
                .obligatorio("idsCarreras", activas)
                .cumple("idsCarreras", todasValidas, Boolean::booleanValue, Mensajes.CARRERAS_NO_DISPONIBLES)
                .lanzarSiHayErrores();
        String correo = correo(a.correoInstitucional());
        alumnoDAO.buscarPorCorreo(correo)
                .filter(otro -> !otro.getLegajo().equals(alumno.getLegajo()))
                .ifPresent(otro -> {
                    throw new ReglaNegocioException(TipoError.CONFLICTO, Mensajes.CORREO_DE_OTRO_ALUMNO);
                });
        actualizarCarreras(alumno, activas);
        alumno.modificarDatos(ValidadorCampos.normalizar(a.nombre()), ValidadorCampos.normalizar(a.apellido()), correo);
        alumnoDAO.actualizar(alumno);
    }

    @Override
    @Transactional
    public void desactivar(Integer legajo) {
        Alumno alumno = activo(legajo);
        alumno.desactivar();
        materiaEnCursoDAO.eliminarPorAlumno(legajo);
        alumnoDAO.actualizar(alumno);
        sesiones.cerrarSesionesDe(legajo);
    }

    @Override
    @Transactional
    public void reactivar(Integer legajo) {
        Alumno alumno = existente(legajo);
        if (alumno.estaActivo()) {
            throw new ReglaNegocioException(TipoError.REGLA, Mensajes.ALUMNO_YA_ACTIVO);
        }
        alumno.reactivar();
        alumnoDAO.actualizar(alumno);
    }

    /**
     * CU16, paso 6: deja como carreras activas del alumno las elegidas. Las activas que se quitan arrastran sus
     * materias en curso; las inactivas que el alumno ya tenía se conservan.
     */
    private void actualizarCarreras(Alumno alumno, List<Carrera> elegidas) {
        Set<Long> idsElegidas = elegidas.stream().map(Carrera::getId).collect(Collectors.toSet());
        for (Carrera actual : new ArrayList<>(alumno.getCarreras())) {
            if (actual.estaActiva() && !idsElegidas.contains(actual.getId())) {
                alumno.quitarCarrera(actual);
                materiaEnCursoDAO.eliminarPorAlumnoYCarrera(alumno.getLegajo(), actual.getId());
            }
        }
        elegidas.stream().filter(c -> !alumno.getCarreras().contains(c)).forEach(alumno::agregarCarrera);
    }

    private List<Carrera> carrerasActivas(List<Long> ids) {
        return idsDistintos(ids).stream()
                .map(carreraDAO::buscarPorId)
                .flatMap(Optional::stream)
                .filter(Carrera::estaActiva)
                .toList();
    }

    private static Set<Long> idsDistintos(List<Long> ids) {
        return ids == null ? Set.of()
                : ids.stream().filter(Objects::nonNull).collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private static String correo(String correo) {
        return correo.trim().toLowerCase(Locale.ROOT);
    }

    private Alumno existente(Integer legajo) {
        return Optional.ofNullable(legajo).flatMap(alumnoDAO::buscarPorId)
                .orElseThrow(() -> new NoEncontradoException(Mensajes.ALUMNO_NO_ENCONTRADO));
    }

    private Alumno activo(Integer legajo) {
        Alumno alumno = existente(legajo);
        if (!alumno.estaActivo()) {
            throw new ReglaNegocioException(TipoError.REGLA, Mensajes.ALUMNO_INACTIVO);
        }
        return alumno;
    }
}
