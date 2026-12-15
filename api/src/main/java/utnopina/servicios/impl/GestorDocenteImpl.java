package utnopina.servicios.impl;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import utnopina.dominio.AsignacionDocente;
import utnopina.dominio.Docente;
import utnopina.dto.DocenteDTO;
import utnopina.dto.FiltroCatalogoDTO;
import utnopina.dto.PaginaDTO;
import utnopina.persistencia.dao.AsignacionDocenteDAO;
import utnopina.persistencia.dao.DAOFactory;
import utnopina.persistencia.dao.DocenteDAO;
import utnopina.servicios.IGestorDocente;
import utnopina.servicios.Mensajes;
import utnopina.servicios.NoEncontradoException;
import utnopina.servicios.ReglaNegocioException;
import utnopina.servicios.TipoError;

/**
 * Controlador GRASP de los docentes: CU26 a CU29 y CU37.
 *
 * <p>El DNI identifica al docente y no se modifica. Al desactivarlo se desactivan también sus asignaciones
 * activas (CU29, D18); al reactivarlo, esas asignaciones siguen inactivas (CU37).</p>
 */
@Service
@DependsOn("configuracionPersistencia")
@Transactional(readOnly = true)
public class GestorDocenteImpl implements IGestorDocente {

    private final DocenteDAO docenteDAO;
    private final AsignacionDocenteDAO asignacionDAO;
    private final Clock reloj;

    /**
     * Crea el gestor con los DAO de {@link DAOFactory#getInstancia()}.
     *
     * @param reloj reloj de la aplicación (fecha de baja de las asignaciones)
     */
    public GestorDocenteImpl(Clock reloj) {
        DAOFactory fabrica = DAOFactory.getInstancia();
        this.docenteDAO = fabrica.getDocenteDAO();
        this.asignacionDAO = fabrica.getAsignacionDocenteDAO();
        this.reloj = reloj;
    }

    @Override
    public PaginaDTO<DocenteDTO> buscar(FiltroCatalogoDTO f) {
        return PaginaDTO.de(docenteDAO.buscar(f), f.getPagina(), Conversores::docente);
    }

    @Override
    @Transactional
    public void darDeAlta(DocenteDTO d) {
        new ValidadorCampos()
                .dni("dni", d.dni())
                .nombrePersona("nombre", d.nombre())
                .nombrePersona("apellido", d.apellido())
                .lanzarSiHayErrores();
        String dni = d.dni().trim();
        if (docenteDAO.buscarPorId(dni).isPresent()) {
            throw new ReglaNegocioException(TipoError.CONFLICTO, Mensajes.DOCENTE_EXISTENTE);
        }
        docenteDAO.guardar(new Docente(dni, ValidadorCampos.normalizar(d.nombre()),
                ValidadorCampos.normalizar(d.apellido())));
    }

    @Override
    @Transactional
    public void modificar(DocenteDTO d) {
        Docente docente = buscar(d.dni());
        if (!docente.estaActivo()) {
            throw new ReglaNegocioException(TipoError.REGLA, Mensajes.DOCENTE_INACTIVO);
        }
        new ValidadorCampos()
                .nombrePersona("nombre", d.nombre())
                .nombrePersona("apellido", d.apellido())
                .lanzarSiHayErrores();
        docente.modificar(ValidadorCampos.normalizar(d.nombre()), ValidadorCampos.normalizar(d.apellido()));
        docenteDAO.actualizar(docente);
    }

    @Override
    @Transactional
    public void desactivar(String dniDocente) {
        Docente docente = buscar(dniDocente);
        if (!docente.estaActivo()) {
            throw new ReglaNegocioException(TipoError.REGLA, Mensajes.DOCENTE_INACTIVO);
        }
        LocalDate hoy = LocalDate.now(reloj);
        for (AsignacionDocente asignacion : asignacionDAO.listarActivasPorDocente(docente.getDni())) {
            asignacion.desactivar(hoy);
            asignacionDAO.actualizar(asignacion);
        }
        docente.desactivar();
        docenteDAO.actualizar(docente);
    }

    @Override
    @Transactional
    public void reactivar(String dniDocente) {
        Docente docente = buscar(dniDocente);
        if (docente.estaActivo()) {
            throw new ReglaNegocioException(TipoError.REGLA, Mensajes.DOCENTE_YA_ACTIVO);
        }
        docente.reactivar();
        docenteDAO.actualizar(docente);
    }

    @Override
    public List<DocenteDTO> listarActivos() {
        return docenteDAO.listarActivos().stream().map(Conversores::docente).toList();
    }

    private Docente buscar(String dni) {
        return Optional.ofNullable(dni).map(String::trim).flatMap(docenteDAO::buscarPorId)
                .orElseThrow(() -> new NoEncontradoException(Mensajes.DOCENTE_NO_ENCONTRADO));
    }
}
