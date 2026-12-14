package utnopina.servicios.impl;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import utnopina.dominio.Materia;
import utnopina.dto.FiltroCatalogoDTO;
import utnopina.dto.MateriaDTO;
import utnopina.dto.PaginaDTO;
import utnopina.persistencia.dao.CarreraMateriaDAO;
import utnopina.persistencia.dao.DAOFactory;
import utnopina.persistencia.dao.MateriaDAO;
import utnopina.servicios.IGestorMateria;
import utnopina.servicios.Mensajes;
import utnopina.servicios.NoEncontradoException;
import utnopina.servicios.ReglaNegocioException;
import utnopina.servicios.TipoError;

/**
 * Controlador GRASP de las materias: CU22 a CU25.
 *
 * <p>El nombre es único entre las materias activas (una misma materia se comparte entre carreras). Además del
 * {@code materiaDAO} de la hoja 4, usa {@code carreraMateriaDAO} para informar las carreras asociadas a cada
 * materia en CU22 (D27).</p>
 */
@Service
@DependsOn("configuracionPersistencia")
@Transactional(readOnly = true)
public class GestorMateriaImpl implements IGestorMateria {

    private final MateriaDAO materiaDAO;
    private final CarreraMateriaDAO carreraMateriaDAO;

    /** Crea el gestor con los DAO de {@link DAOFactory#getInstancia()}. */
    public GestorMateriaImpl() {
        DAOFactory fabrica = DAOFactory.getInstancia();
        this.materiaDAO = fabrica.getMateriaDAO();
        this.carreraMateriaDAO = fabrica.getCarreraMateriaDAO();
    }

    @Override
    public PaginaDTO<MateriaDTO> buscar(FiltroCatalogoDTO f) {
        Map<Long, List<String>> carrerasPorMateria = carreraMateriaDAO.listar().stream()
                .collect(Collectors.groupingBy(cm -> cm.getMateria().getId(),
                        Collectors.mapping(cm -> cm.getCarrera().getNombre(), Collectors.toList())));
        return PaginaDTO.de(materiaDAO.buscar(f), f.getPagina(), m -> Conversores.materia(m,
                carrerasPorMateria.getOrDefault(m.getId(), List.of()).stream().sorted(Conversores.ALFABETICO).toList()));
    }

    @Override
    @Transactional
    public void darDeAlta(MateriaDTO m) {
        String nombre = validar(m);
        if (materiaDAO.buscarActivaPorNombre(nombre).isPresent()) {
            throw new ReglaNegocioException(TipoError.CONFLICTO, Mensajes.MATERIA_EXISTENTE);
        }
        materiaDAO.guardar(new Materia(nombre, ValidadorCampos.normalizarOpcional(m.descripcion())));
    }

    @Override
    @Transactional
    public void modificar(MateriaDTO m) {
        Materia materia = activa(m.id());
        String nombre = validar(m);
        materiaDAO.buscarActivaPorNombre(nombre)
                .filter(otra -> !otra.getId().equals(materia.getId()))
                .ifPresent(otra -> {
                    throw new ReglaNegocioException(TipoError.CONFLICTO, Mensajes.MATERIA_DUPLICADA);
                });
        materia.modificar(nombre, ValidadorCampos.normalizarOpcional(m.descripcion()));
        materiaDAO.actualizar(materia);
    }

    @Override
    @Transactional
    public void desactivar(Long idMateria) {
        Materia materia = activa(idMateria);
        materia.desactivar();
        materiaDAO.actualizar(materia);
    }

    @Override
    public List<MateriaDTO> listarActivas() {
        return materiaDAO.listarActivas().stream().map(m -> Conversores.materia(m, List.of())).toList();
    }

    private static String validar(MateriaDTO m) {
        new ValidadorCampos()
                .texto("nombre", m.nombre(), ValidadorCampos.MAXIMO_NOMBRE_CATALOGO, Mensajes.MAXIMO_150)
                .textoOpcional("descripcion", m.descripcion(), ValidadorCampos.MAXIMO_DESCRIPCION, Mensajes.MAXIMO_500)
                .lanzarSiHayErrores();
        return ValidadorCampos.normalizar(m.nombre());
    }

    private Materia activa(Long idMateria) {
        Materia materia = Optional.ofNullable(idMateria).flatMap(materiaDAO::buscarPorId)
                .orElseThrow(() -> new NoEncontradoException(Mensajes.MATERIA_NO_ENCONTRADA));
        if (!materia.estaActiva()) {
            throw new ReglaNegocioException(TipoError.REGLA, Mensajes.MATERIA_INACTIVA);
        }
        return materia;
    }
}
