package utnopina.servicios.impl;

import java.util.List;
import java.util.Optional;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import utnopina.dominio.Carrera;
import utnopina.dto.CarreraDTO;
import utnopina.dto.FiltroCatalogoDTO;
import utnopina.dto.PaginaDTO;
import utnopina.persistencia.dao.CarreraDAO;
import utnopina.persistencia.dao.DAOFactory;
import utnopina.servicios.IGestorCarrera;
import utnopina.servicios.Mensajes;
import utnopina.servicios.NoEncontradoException;
import utnopina.servicios.ReglaNegocioException;
import utnopina.servicios.TipoError;

/**
 * Controlador GRASP de las carreras: CU18 a CU21.
 *
 * <p>El nombre es único entre las carreras activas, sin distinguir mayúsculas ni espacios sobrantes
 * (decisión 29). Una carrera desactivada no se reactiva: si vuelve a dictarse, se da de alta otra.</p>
 */
@Service
@DependsOn("configuracionPersistencia")
@Transactional(readOnly = true)
public class GestorCarreraImpl implements IGestorCarrera {

    private final CarreraDAO carreraDAO;

    /** Crea el gestor con el DAO de {@link DAOFactory#getInstancia()}. */
    public GestorCarreraImpl() {
        this.carreraDAO = DAOFactory.getInstancia().getCarreraDAO();
    }

    @Override
    public PaginaDTO<CarreraDTO> buscar(FiltroCatalogoDTO f) {
        return PaginaDTO.de(carreraDAO.buscar(f), f.getPagina(), Conversores::carrera);
    }

    @Override
    @Transactional
    public void darDeAlta(CarreraDTO c) {
        String nombre = validar(c);
        if (carreraDAO.buscarActivaPorNombre(nombre).isPresent()) {
            throw new ReglaNegocioException(TipoError.CONFLICTO, Mensajes.CARRERA_EXISTENTE);
        }
        carreraDAO.guardar(new Carrera(nombre));
    }

    @Override
    @Transactional
    public void modificar(CarreraDTO c) {
        Carrera carrera = activa(c.id());
        String nombre = validar(c);
        carreraDAO.buscarActivaPorNombre(nombre)
                .filter(otra -> !otra.getId().equals(carrera.getId()))
                .ifPresent(otra -> {
                    throw new ReglaNegocioException(TipoError.CONFLICTO, Mensajes.CARRERA_DUPLICADA);
                });
        carrera.modificarNombre(nombre);
        carreraDAO.actualizar(carrera);
    }

    @Override
    @Transactional
    public void desactivar(Long idCarrera) {
        Carrera carrera = activa(idCarrera);
        carrera.desactivar();
        carreraDAO.actualizar(carrera);
    }

    @Override
    public List<CarreraDTO> listarActivas() {
        return carreraDAO.listarActivas().stream().map(Conversores::carrera).toList();
    }

    @Override
    public List<CarreraDTO> listarTodas() {
        return carreraDAO.listar().stream().map(Conversores::carrera).toList();
    }

    private static String validar(CarreraDTO c) {
        new ValidadorCampos()
                .texto("nombre", c.nombre(), ValidadorCampos.MAXIMO_NOMBRE_CATALOGO, Mensajes.MAXIMO_150)
                .lanzarSiHayErrores();
        return ValidadorCampos.normalizar(c.nombre());
    }

    private Carrera activa(Long idCarrera) {
        Carrera carrera = Optional.ofNullable(idCarrera).flatMap(carreraDAO::buscarPorId)
                .orElseThrow(() -> new NoEncontradoException(Mensajes.CARRERA_NO_ENCONTRADA));
        if (!carrera.estaActiva()) {
            throw new ReglaNegocioException(TipoError.REGLA, Mensajes.CARRERA_INACTIVA);
        }
        return carrera;
    }
}
