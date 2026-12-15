package utnopina.servicios.impl;

import java.text.Collator;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import utnopina.dominio.Alumno;
import utnopina.dominio.Carrera;
import utnopina.dominio.CodigoVerificacion;
import utnopina.dominio.EnlaceRecuperacion;
import utnopina.dominio.EstadoCuenta;
import utnopina.dominio.TokenUnSoloUso;
import utnopina.dto.CambioContrasenaDTO;
import utnopina.dto.PerfilAlumnoDTO;
import utnopina.dto.RegistroAlumnoDTO;
import utnopina.infraestructura.correo.ServicioCorreo;
import utnopina.infraestructura.seguridad.GeneradorToken;
import utnopina.infraestructura.seguridad.HasherContrasena;
import utnopina.infraestructura.seguridad.ValidadorContrasena;
import utnopina.persistencia.dao.AlumnoDAO;
import utnopina.persistencia.dao.DAOFactory;
import utnopina.persistencia.dao.TokenDAO;
import utnopina.servicios.IGestorCuenta;
import utnopina.servicios.Mensajes;
import utnopina.servicios.NoEncontradoException;
import utnopina.servicios.ReglaNegocioException;
import utnopina.servicios.TipoError;

/**
 * Controlador GRASP de la cuenta del alumno: CU01, CU03, CU05 y CU06.
 *
 * <p>El código de verificación y el enlace de recuperación son de un solo uso y vencen a los
 * 15 minutos (RNF04). Al emitir uno nuevo se invalidan los anteriores del alumno.</p>
 */
@Service
@DependsOn("configuracionPersistencia")
public class GestorCuentaImpl implements IGestorCuenta {

    private static final String RUTA_RESTABLECER = "/restablecer/";

    private final AlumnoDAO alumnoDAO;
    private final TokenDAO tokenDAO;
    private final ServicioCorreo correo;
    private final GeneradorToken generador;
    private final HasherContrasena hasher;
    private final ValidadorContrasena validador;
    private final Clock reloj;
    private final String urlFrontend;

    /**
     * Crea el gestor. Los DAO se obtienen de {@link DAOFactory#getInstancia()}.
     *
     * @param correo      servicio de correo institucional
     * @param generador   generador de códigos y tokens
     * @param hasher      hash de contraseñas
     * @param validador   reglas de contraseña de RF02
     * @param reloj       reloj de la aplicación
     * @param urlFrontend URL base del frontend, para armar el enlace de recuperación
     */
    public GestorCuentaImpl(ServicioCorreo correo, GeneradorToken generador, HasherContrasena hasher,
                            ValidadorContrasena validador, Clock reloj,
                            @Value("${app.frontend-url}") String urlFrontend) {
        DAOFactory fabrica = DAOFactory.getInstancia();
        this.alumnoDAO = fabrica.getAlumnoDAO();
        this.tokenDAO = fabrica.getTokenDAO();
        this.correo = correo;
        this.generador = generador;
        this.hasher = hasher;
        this.validador = validador;
        this.reloj = reloj;
        this.urlFrontend = urlFrontend.endsWith("/") ? urlFrontend.substring(0, urlFrontend.length() - 1) : urlFrontend;
    }

    // ------------------------------------------------------------------ CU01

    @Override
    @Transactional
    public void solicitarRegistro(RegistroAlumnoDTO r) {
        Alumno alumno = alumnoDAO.buscarPorId(r.legajo())
                .filter(Alumno::estaActivo)
                .filter(a -> a.getDni().equals(r.dni()))
                .orElseThrow(() -> new NoEncontradoException(Mensajes.ALUMNO_ACTIVO_NO_ENCONTRADO));
        exigirCuentaPendiente(alumno);
        if (!alumno.getCorreoInstitucional().equalsIgnoreCase(r.correoInstitucional().trim())) {
            throw new ReglaNegocioException(TipoError.REGLA, Mensajes.CORREO_NO_COINCIDE,
                    Map.of("correoInstitucional", Mensajes.CORREO_NO_COINCIDE));
        }
        emitirCodigo(alumno);
    }

    /**
     * {@inheritDoc}
     *
     * <p>Si el código venció se emite y envía uno nuevo, y ese alta se confirma aunque el método termine
     * con la excepción de "código vencido" (CU01, alt. 11.2: vuelve al paso 8).</p>
     */
    @Override
    @Transactional(noRollbackFor = ReglaNegocioException.class)
    public void verificarCodigo(Integer legajo, String codigo) {
        Alumno alumno = alumnoPendiente(legajo);
        TokenUnSoloUso ultimo = tokenDAO.buscarUltimoPorAlumno(legajo, CodigoVerificacion.TIPO)
                .filter(t -> !t.isUsado())
                .orElseThrow(codigoIncorrecto());
        if (!ultimo.estaVigente(ahora())) {
            emitirCodigo(alumno);
            throw new ReglaNegocioException(TipoError.REGLA, Mensajes.CODIGO_VENCIDO);
        }
        if (!ultimo.getValor().equals(codigo)) {
            throw codigoIncorrecto().get();
        }
        ultimo.marcarUsado();
        tokenDAO.actualizar(ultimo);
    }

    /**
     * {@inheritDoc}
     *
     * <p>Decisión 7: exige que el último código del alumno se haya verificado y que su plazo de
     * 15 minutos no haya terminado. Si no, envía un código nuevo e informa el vencimiento.</p>
     */
    @Override
    @Transactional(noRollbackFor = ReglaNegocioException.class)
    public void definirContrasena(Integer legajo, CambioContrasenaDTO c) {
        Alumno alumno = alumnoPendiente(legajo);
        LocalDateTime ahora = ahora();
        boolean verificado = tokenDAO.buscarUltimoPorAlumno(legajo, CodigoVerificacion.TIPO)
                .filter(TokenUnSoloUso::isUsado)
                .filter(t -> ahora.isBefore(t.getFechaVencimiento()))
                .isPresent();
        if (!verificado) {
            emitirCodigo(alumno);
            throw new ReglaNegocioException(TipoError.REGLA, Mensajes.CODIGO_VENCIDO);
        }
        ControlContrasena.exigirFormato(validador, c);
        alumno.activarCuenta(hasher.hashear(c.nuevaContrasena()));
        alumnoDAO.actualizar(alumno);
    }

    // ------------------------------------------------------------------ CU03

    @Override
    @Transactional
    public void solicitarRestablecimiento(String correoIngresado) {
        Alumno alumno = alumnoDAO.buscarPorCorreo(correoIngresado)
                .filter(Alumno::estaHabilitadoParaIngresar)
                .orElseThrow(() -> new ReglaNegocioException(TipoError.REGLA, Mensajes.SIN_CUENTA_ACTIVA_PARA_CORREO,
                        Map.of("correo", Mensajes.SIN_CUENTA_ACTIVA_PARA_CORREO)));
        tokenDAO.invalidarVigentes(alumno.getLegajo());
        String valor = valorUnico(generador::tokenSeguro);
        tokenDAO.guardar(new EnlaceRecuperacion(alumno, valor, ahora()));
        correo.enviarEnlaceRecuperacion(alumno.getCorreoInstitucional(), urlFrontend + RUTA_RESTABLECER + valor);
    }

    @Override
    @Transactional(readOnly = true)
    public void validarEnlace(String enlace) {
        enlaceVigente(enlace);
    }

    @Override
    @Transactional
    public void restablecerContrasena(String enlace, CambioContrasenaDTO c) {
        TokenUnSoloUso token = enlaceVigente(enlace);
        ControlContrasena.exigirFormato(validador, c);
        Alumno alumno = token.getAlumno();
        alumno.cambiarContrasena(hasher.hashear(c.nuevaContrasena()));
        token.marcarUsado();
        alumnoDAO.actualizar(alumno);
        tokenDAO.actualizar(token);
    }

    // ------------------------------------------------------------------ CU05 y CU06

    @Override
    @Transactional(readOnly = true)
    public PerfilAlumnoDTO consultarPerfil(Integer legajo) {
        Alumno a = alumnoDAO.buscarPorId(legajo)
                .orElseThrow(() -> new NoEncontradoException(Mensajes.PERFIL_NO_DISPONIBLE));
        Collator collator = Collator.getInstance(Locale.of("es", "AR"));
        List<String> carreras = a.getCarreras().stream()
                .sorted(Comparator.comparing(Carrera::getNombre, collator))
                .map(car -> car.estaActiva() ? car.getNombre() : car.getNombre() + " (Inactiva)")
                .toList();
        return new PerfilAlumnoDTO(a.getNombre(), a.getApellido(), a.getDni(), a.getLegajo(),
                a.getCorreoInstitucional(), carreras);
    }

    @Override
    @Transactional
    public void modificarContrasena(Integer legajo, CambioContrasenaDTO c) {
        Map<String, String> errores = ControlContrasena.errores(validador, c);
        if (c.contrasenaActual() == null || c.contrasenaActual().isEmpty()) {
            errores.put(ControlContrasena.CAMPO_ACTUAL, Mensajes.OBLIGATORIO);
        }
        if (!errores.isEmpty()) {
            throw ReglaNegocioException.validacion(errores);
        }
        Alumno alumno = alumnoDAO.buscarPorId(legajo)
                .orElseThrow(() -> new NoEncontradoException(Mensajes.PERFIL_NO_DISPONIBLE));
        if (!alumno.verificarContrasena(c.contrasenaActual(), hasher)) {
            throw new ReglaNegocioException(TipoError.REGLA, Mensajes.CONTRASENA_ACTUAL_INCORRECTA,
                    Map.of(ControlContrasena.CAMPO_ACTUAL, Mensajes.CONTRASENA_ACTUAL_INCORRECTA));
        }
        alumno.cambiarContrasena(hasher.hashear(c.nuevaContrasena()));
        alumnoDAO.actualizar(alumno);
    }

    // ------------------------------------------------------------------ auxiliares

    private Alumno alumnoPendiente(Integer legajo) {
        Alumno alumno = alumnoDAO.buscarPorId(legajo)
                .filter(Alumno::estaActivo)
                .orElseThrow(() -> new NoEncontradoException(Mensajes.ALUMNO_ACTIVO_NO_ENCONTRADO));
        exigirCuentaPendiente(alumno);
        return alumno;
    }

    private static void exigirCuentaPendiente(Alumno alumno) {
        if (alumno.getEstadoCuenta() != EstadoCuenta.PENDIENTE_ACTIVACION) {
            throw new ReglaNegocioException(TipoError.CONFLICTO, Mensajes.CUENTA_YA_ACTIVA);
        }
    }

    /** CU01, paso 8: invalida los códigos anteriores, genera uno nuevo y lo envía. */
    private void emitirCodigo(Alumno alumno) {
        tokenDAO.invalidarVigentes(alumno.getLegajo());
        String codigo = valorUnico(() -> generador.codigoNumerico(CodigoVerificacion.DIGITOS));
        tokenDAO.guardar(new CodigoVerificacion(alumno, codigo, ahora()));
        correo.enviarCodigoVerificacion(alumno.getCorreoInstitucional(), codigo);
    }

    /** Decisión 6: el DER pide UNIQUE(valor), así que se regenera mientras el valor ya exista. */
    private String valorUnico(Supplier<String> generar) {
        String valor;
        do {
            valor = generar.get();
        } while (tokenDAO.buscarPorValor(valor).isPresent());
        return valor;
    }

    private TokenUnSoloUso enlaceVigente(String enlace) {
        return tokenDAO.buscarPorValor(enlace)
                .filter(EnlaceRecuperacion.class::isInstance)
                .filter(t -> t.estaVigente(ahora()))
                .filter(t -> t.getAlumno().estaHabilitadoParaIngresar())
                .orElseThrow(() -> new NoEncontradoException(Mensajes.ENLACE_INVALIDO));
    }

    private static Supplier<ReglaNegocioException> codigoIncorrecto() {
        return () -> new ReglaNegocioException(TipoError.REGLA, Mensajes.CODIGO_INCORRECTO,
                Map.of("codigo", Mensajes.CODIGO_INCORRECTO));
    }

    private LocalDateTime ahora() {
        return LocalDateTime.now(reloj);
    }
}
