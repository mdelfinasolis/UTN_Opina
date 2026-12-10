package utnopina.servicios.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import utnopina.RelojAjustable;
import utnopina.dominio.Alumno;
import utnopina.dominio.Carrera;
import utnopina.dominio.CodigoVerificacion;
import utnopina.dominio.EnlaceRecuperacion;
import utnopina.dominio.EstadoCuenta;
import utnopina.dominio.TokenUnSoloUso;
import utnopina.dto.CambioContrasenaDTO;
import utnopina.dto.PerfilAlumnoDTO;
import utnopina.dto.RegistroAlumnoDTO;
import utnopina.infraestructura.correo.CorreoNoDisponibleException;
import utnopina.infraestructura.correo.ServicioCorreo;
import utnopina.infraestructura.seguridad.BCryptHasher;
import utnopina.infraestructura.seguridad.GeneradorToken;
import utnopina.infraestructura.seguridad.ValidadorContrasena;
import utnopina.persistencia.dao.AlumnoDAO;
import utnopina.persistencia.dao.DAOFactory;
import utnopina.persistencia.dao.TokenDAO;
import utnopina.servicios.Mensajes;
import utnopina.servicios.NoEncontradoException;
import utnopina.servicios.ReglaNegocioException;
import utnopina.servicios.TipoError;

/** Flujos principales y alternativos de CU01, CU03, CU05 y CU06. */
@ExtendWith(MockitoExtension.class)
class GestorCuentaImplTest {

    private static final LocalDateTime INICIO = LocalDateTime.of(2026, 12, 10, 10, 0);
    private static final String CORREO = "tdominguez@frsf.utn.edu.ar";

    @Mock
    private AlumnoDAO alumnoDAO;
    @Mock
    private TokenDAO tokenDAO;
    @Mock
    private ServicioCorreo correo;
    @Mock
    private GeneradorToken generador;

    private final BCryptHasher hasher = new BCryptHasher(4);
    private RelojAjustable reloj;
    private GestorCuentaImpl gestor;
    private Alumno pendiente;

    @BeforeEach
    void crear() {
        DAOFactory fabrica = mock(DAOFactory.class);
        when(fabrica.getAlumnoDAO()).thenReturn(alumnoDAO);
        when(fabrica.getTokenDAO()).thenReturn(tokenDAO);
        DAOFactory.establecerInstancia(fabrica);
        reloj = new RelojAjustable(INICIO);
        gestor = new GestorCuentaImpl(correo, generador, hasher, new ValidadorContrasena(), reloj, "http://localhost:3000/");
        pendiente = new Alumno(23150, "43870112", "Tomás", "Domínguez", CORREO);
        lenient().when(tokenDAO.guardar(any())).thenAnswer(i -> i.getArgument(0));
        lenient().when(tokenDAO.buscarPorValor(anyString())).thenReturn(Optional.empty());
        lenient().when(generador.codigoNumerico(6)).thenReturn("123456");
    }

    private static CambioContrasenaDTO cambio(String nueva) {
        return new CambioContrasenaDTO(null, nueva, nueva);
    }

    private ReglaNegocioException regla(Runnable r) {
        return (ReglaNegocioException) org.assertj.core.api.Assertions.catchThrowable(r::run);
    }

    @Nested
    class Cu01SolicitarRegistro {

        @Test
        void conDatosCorrectosEmiteYEnviaUnCodigoDe15Minutos() {
            when(alumnoDAO.buscarPorId(23150)).thenReturn(Optional.of(pendiente));
            gestor.solicitarRegistro(new RegistroAlumnoDTO(23150, "43870112", " TDominguez@FRSF.utn.edu.ar "));

            ArgumentCaptor<TokenUnSoloUso> token = ArgumentCaptor.forClass(TokenUnSoloUso.class);
            verify(tokenDAO).invalidarVigentes(23150);
            verify(tokenDAO).guardar(token.capture());
            assertThat(token.getValue()).isInstanceOf(CodigoVerificacion.class);
            assertThat(token.getValue().getValor()).isEqualTo("123456");
            assertThat(token.getValue().getFechaVencimiento()).isEqualTo(INICIO.plusMinutes(15));
            verify(correo).enviarCodigoVerificacion(CORREO, "123456");
        }

        @Test
        void alt5LegajoInexistenteDniDistintoOAlumnoInactivo() {
            when(alumnoDAO.buscarPorId(99999)).thenReturn(Optional.empty());
            assertThatThrownBy(() -> gestor.solicitarRegistro(new RegistroAlumnoDTO(99999, "43870112", CORREO)))
                    .isInstanceOf(NoEncontradoException.class).hasMessage(Mensajes.ALUMNO_ACTIVO_NO_ENCONTRADO);

            when(alumnoDAO.buscarPorId(23150)).thenReturn(Optional.of(pendiente));
            assertThatThrownBy(() -> gestor.solicitarRegistro(new RegistroAlumnoDTO(23150, "11111111", CORREO)))
                    .isInstanceOf(NoEncontradoException.class).hasMessage(Mensajes.ALUMNO_ACTIVO_NO_ENCONTRADO);

            pendiente.desactivar();
            assertThatThrownBy(() -> gestor.solicitarRegistro(new RegistroAlumnoDTO(23150, "43870112", CORREO)))
                    .isInstanceOf(NoEncontradoException.class).hasMessage(Mensajes.ALUMNO_ACTIVO_NO_ENCONTRADO);
            verify(correo, never()).enviarCodigoVerificacion(anyString(), anyString());
        }

        @Test
        void alt6CuentaYaActiva() {
            pendiente.activarCuenta(hasher.hashear("Tomas2026"));
            when(alumnoDAO.buscarPorId(23150)).thenReturn(Optional.of(pendiente));
            ReglaNegocioException e = regla(() -> gestor.solicitarRegistro(new RegistroAlumnoDTO(23150, "43870112", CORREO)));
            assertThat(e.getTipo()).isEqualTo(TipoError.CONFLICTO);
            assertThat(e).hasMessage(Mensajes.CUENTA_YA_ACTIVA);
        }

        @Test
        void alt7CorreoDistintoDelRegistrado() {
            when(alumnoDAO.buscarPorId(23150)).thenReturn(Optional.of(pendiente));
            ReglaNegocioException e = regla(() -> gestor.solicitarRegistro(
                    new RegistroAlumnoDTO(23150, "43870112", "otro@frsf.utn.edu.ar")));
            assertThat(e).hasMessage(Mensajes.CORREO_NO_COINCIDE);
            assertThat(e.getErrores()).containsKey("correoInstitucional");
            verify(tokenDAO, never()).guardar(any());
        }

        @Test
        void correoNoDisponiblePropagaLaExcepcion() {
            when(alumnoDAO.buscarPorId(23150)).thenReturn(Optional.of(pendiente));
            doThrow(new CorreoNoDisponibleException(new RuntimeException("SMTP caído")))
                    .when(correo).enviarCodigoVerificacion(anyString(), anyString());
            assertThatThrownBy(() -> gestor.solicitarRegistro(new RegistroAlumnoDTO(23150, "43870112", CORREO)))
                    .isInstanceOf(CorreoNoDisponibleException.class);
        }

        @Test
        void siElCodigoYaExisteGeneraOtro() {
            when(alumnoDAO.buscarPorId(23150)).thenReturn(Optional.of(pendiente));
            when(generador.codigoNumerico(6)).thenReturn("111111", "222222");
            when(tokenDAO.buscarPorValor("111111")).thenReturn(Optional.of(new CodigoVerificacion(pendiente, "111111", INICIO)));
            gestor.solicitarRegistro(new RegistroAlumnoDTO(23150, "43870112", CORREO));
            verify(correo).enviarCodigoVerificacion(CORREO, "222222");
        }
    }

    @Nested
    class Cu01VerificarCodigo {

        private CodigoVerificacion codigo;

        @BeforeEach
        void codigoEmitido() {
            codigo = new CodigoVerificacion(pendiente, "654321", INICIO);
            lenient().when(alumnoDAO.buscarPorId(23150)).thenReturn(Optional.of(pendiente));
            lenient().when(tokenDAO.buscarUltimoPorAlumno(23150, CodigoVerificacion.TIPO)).thenReturn(Optional.of(codigo));
        }

        @Test
        void codigoCorrectoYVigenteQuedaUsado() {
            reloj.avanzar(Duration.ofMinutes(14).plusSeconds(59));
            gestor.verificarCodigo(23150, "654321");
            assertThat(codigo.isUsado()).isTrue();
            verify(tokenDAO).actualizar(codigo);
        }

        @Test
        void alt12CodigoIncorrecto() {
            ReglaNegocioException e = regla(() -> gestor.verificarCodigo(23150, "000000"));
            assertThat(e).hasMessage(Mensajes.CODIGO_INCORRECTO);
            assertThat(codigo.isUsado()).isFalse();
        }

        @Test
        void alt11CodigoVencidoALos15MinutosEnviaUnoNuevo() {
            reloj.avanzar(Duration.ofMinutes(15));
            ReglaNegocioException e = regla(() -> gestor.verificarCodigo(23150, "654321"));
            assertThat(e).hasMessage(Mensajes.CODIGO_VENCIDO);
            verify(tokenDAO).invalidarVigentes(23150);
            verify(correo).enviarCodigoVerificacion(CORREO, "123456");
        }

        @Test
        void unCodigoUsadoNoSirveDeNuevo() {
            codigo.marcarUsado();
            assertThat(regla(() -> gestor.verificarCodigo(23150, "654321"))).hasMessage(Mensajes.CODIGO_INCORRECTO);
        }

        @Test
        void sinCodigoEmitidoEsIncorrecto() {
            when(tokenDAO.buscarUltimoPorAlumno(23150, CodigoVerificacion.TIPO)).thenReturn(Optional.empty());
            assertThat(regla(() -> gestor.verificarCodigo(23150, "654321"))).hasMessage(Mensajes.CODIGO_INCORRECTO);
        }

        @Test
        void cuentaYaActivadaInformaElConflicto() {
            pendiente.activarCuenta(hasher.hashear("Tomas2026"));
            assertThat(regla(() -> gestor.verificarCodigo(23150, "654321")).getTipo()).isEqualTo(TipoError.CONFLICTO);
        }
    }

    @Nested
    class Cu01DefinirContrasena {

        private CodigoVerificacion codigo;

        @BeforeEach
        void codigoEmitido() {
            codigo = new CodigoVerificacion(pendiente, "654321", INICIO);
            lenient().when(alumnoDAO.buscarPorId(23150)).thenReturn(Optional.of(pendiente));
            lenient().when(tokenDAO.buscarUltimoPorAlumno(23150, CodigoVerificacion.TIPO)).thenReturn(Optional.of(codigo));
        }

        @Test
        void conCodigoVerificadoActivaLaCuentaConHash() {
            codigo.marcarUsado();
            reloj.avanzar(Duration.ofMinutes(10));
            gestor.definirContrasena(23150, cambio("Tomás2026!"));
            assertThat(pendiente.getEstadoCuenta()).isEqualTo(EstadoCuenta.ACTIVA);
            assertThat(pendiente.getContrasenaHash()).isNotEqualTo("Tomás2026!");
            assertThat(hasher.verificar("Tomás2026!", pendiente.getContrasenaHash())).isTrue();
            verify(alumnoDAO).actualizar(pendiente);
        }

        @Test
        void decision7SinVerificarElCodigoSeInformaVencidoYSeReenvia() {
            assertThat(regla(() -> gestor.definirContrasena(23150, cambio("Tomas2026")))).hasMessage(Mensajes.CODIGO_VENCIDO);
            verify(correo).enviarCodigoVerificacion(CORREO, "123456");
            assertThat(pendiente.getEstadoCuenta()).isEqualTo(EstadoCuenta.PENDIENTE_ACTIVACION);
        }

        @Test
        void decision7CodigoVerificadoPeroFueraDeSusQuinceMinutos() {
            codigo.marcarUsado();
            reloj.avanzar(Duration.ofMinutes(15));
            assertThat(regla(() -> gestor.definirContrasena(23150, cambio("Tomas2026")))).hasMessage(Mensajes.CODIGO_VENCIDO);
        }

        @Test
        void alt15FormatoInvalidoYConfirmacionDistinta() {
            codigo.marcarUsado();
            ReglaNegocioException e = regla(() -> gestor.definirContrasena(23150,
                    new CambioContrasenaDTO(null, "tomas", "tomas2")));
            assertThat(e.getTipo()).isEqualTo(TipoError.VALIDACION);
            assertThat(e.getErrores()).containsEntry("confirmacion", Mensajes.CONTRASENAS_NO_COINCIDEN)
                    .hasEntrySatisfying("nuevaContrasena", m -> assertThat(m)
                            .contains("Debe tener entre 8 y 64 caracteres.")
                            .contains("Debe contener al menos una letra mayúscula.")
                            .contains("Debe contener al menos un número."));
            assertThat(pendiente.getEstadoCuenta()).isEqualTo(EstadoCuenta.PENDIENTE_ACTIVACION);
        }
    }

    @Nested
    class Cu03Restablecimiento {

        private Alumno activo;

        @BeforeEach
        void alumnoConCuenta() {
            activo = new Alumno(22964, "43301458", "Federico", "Luna", "fluna@frsf.utn.edu.ar");
            activo.activarCuenta(hasher.hashear("Federico2026"));
        }

        @Test
        void enviaUnEnlaceConTokenDe64CaracteresYUrlDelFrontend() {
            when(alumnoDAO.buscarPorCorreo("fluna@frsf.utn.edu.ar")).thenReturn(Optional.of(activo));
            when(generador.tokenSeguro()).thenReturn("a".repeat(64));
            gestor.solicitarRestablecimiento("fluna@frsf.utn.edu.ar");
            verify(tokenDAO).invalidarVigentes(22964);
            verify(tokenDAO).guardar(any(EnlaceRecuperacion.class));
            verify(correo).enviarEnlaceRecuperacion("fluna@frsf.utn.edu.ar", "http://localhost:3000/restablecer/" + "a".repeat(64));
        }

        @Test
        void alt5SinCuentaActivaParaElCorreo() {
            when(alumnoDAO.buscarPorCorreo(anyString())).thenReturn(Optional.empty());
            assertThat(regla(() -> gestor.solicitarRestablecimiento("nadie@frsf.utn.edu.ar")))
                    .hasMessage(Mensajes.SIN_CUENTA_ACTIVA_PARA_CORREO);

            when(alumnoDAO.buscarPorCorreo(CORREO)).thenReturn(Optional.of(pendiente));
            assertThat(regla(() -> gestor.solicitarRestablecimiento(CORREO))).hasMessage(Mensajes.SIN_CUENTA_ACTIVA_PARA_CORREO);

            activo.desactivar();
            when(alumnoDAO.buscarPorCorreo("fluna@frsf.utn.edu.ar")).thenReturn(Optional.of(activo));
            assertThat(regla(() -> gestor.solicitarRestablecimiento("fluna@frsf.utn.edu.ar")))
                    .hasMessage(Mensajes.SIN_CUENTA_ACTIVA_PARA_CORREO);
            verify(correo, never()).enviarEnlaceRecuperacion(anyString(), anyString());
        }

        @Test
        void restablecerConEnlaceVigenteCambiaLaContrasenaYUsaElEnlace() {
            EnlaceRecuperacion enlace = new EnlaceRecuperacion(activo, "b".repeat(64), INICIO);
            when(tokenDAO.buscarPorValor("b".repeat(64))).thenReturn(Optional.of(enlace));
            reloj.avanzar(Duration.ofMinutes(14));
            gestor.validarEnlace("b".repeat(64));
            gestor.restablecerContrasena("b".repeat(64), cambio("Federico2027"));
            assertThat(hasher.verificar("Federico2027", activo.getContrasenaHash())).isTrue();
            assertThat(enlace.isUsado()).isTrue();
        }

        @Test
        void alt9EnlaceVencidoUsadoInexistenteDeOtroTipoOAlumnoDesactivado() {
            EnlaceRecuperacion enlace = new EnlaceRecuperacion(activo, "c".repeat(64), INICIO);
            when(tokenDAO.buscarPorValor("c".repeat(64))).thenReturn(Optional.of(enlace));
            when(tokenDAO.buscarPorValor("123456")).thenReturn(Optional.of(new CodigoVerificacion(activo, "123456", INICIO)));

            assertThatThrownBy(() -> gestor.validarEnlace("x")).hasMessage(Mensajes.ENLACE_INVALIDO);
            assertThatThrownBy(() -> gestor.validarEnlace("123456")).hasMessage(Mensajes.ENLACE_INVALIDO);
            activo.desactivar();
            assertThatThrownBy(() -> gestor.validarEnlace("c".repeat(64))).hasMessage(Mensajes.ENLACE_INVALIDO);
            activo.reactivar();
            enlace.marcarUsado();
            assertThatThrownBy(() -> gestor.validarEnlace("c".repeat(64))).hasMessage(Mensajes.ENLACE_INVALIDO);

            EnlaceRecuperacion otro = new EnlaceRecuperacion(activo, "d".repeat(64), INICIO);
            when(tokenDAO.buscarPorValor("d".repeat(64))).thenReturn(Optional.of(otro));
            reloj.avanzar(Duration.ofMinutes(15));
            assertThatThrownBy(() -> gestor.restablecerContrasena("d".repeat(64), cambio("Federico2027")))
                    .isInstanceOf(NoEncontradoException.class).hasMessage(Mensajes.ENLACE_INVALIDO);
            assertThat(hasher.verificar("Federico2026", activo.getContrasenaHash())).isTrue();
        }

        @Test
        void alt12FormatoInvalidoNoUsaElEnlace() {
            EnlaceRecuperacion enlace = new EnlaceRecuperacion(activo, "e".repeat(64), INICIO);
            when(tokenDAO.buscarPorValor("e".repeat(64))).thenReturn(Optional.of(enlace));
            assertThat(regla(() -> gestor.restablecerContrasena("e".repeat(64), cambio("federico"))).getTipo())
                    .isEqualTo(TipoError.VALIDACION);
            assertThat(enlace.isUsado()).isFalse();
        }
    }

    @Nested
    class Cu05Cu06Perfil {

        private Alumno camila;

        @BeforeEach
        void alumno() {
            camila = new Alumno(24817, "44123456", "Camila", "Herrera", "cherrera@frsf.utn.edu.ar");
            camila.activarCuenta(hasher.hashear("Camila2026"));
        }

        @Test
        void perfilConCarrerasEnOrdenAlfabeticoYLasInactivasMarcadas() {
            Carrera sistemas = new Carrera("Ingeniería en Sistemas de Información");
            Carrera industrial = new Carrera("Ingeniería Industrial");
            Carrera electrica = new Carrera("Ingeniería Eléctrica");
            industrial.desactivar();
            camila.agregarCarrera(sistemas);
            camila.agregarCarrera(industrial);
            camila.agregarCarrera(electrica);
            when(alumnoDAO.buscarPorId(24817)).thenReturn(Optional.of(camila));

            PerfilAlumnoDTO perfil = gestor.consultarPerfil(24817);
            assertThat(perfil.legajo()).isEqualTo(24817);
            assertThat(perfil.correoInstitucional()).isEqualTo("cherrera@frsf.utn.edu.ar");
            assertThat(perfil.carreras()).containsExactly("Ingeniería Eléctrica",
                    "Ingeniería en Sistemas de Información", "Ingeniería Industrial (Inactiva)");
        }

        @Test
        void perfilNoDisponible() {
            when(alumnoDAO.buscarPorId(24817)).thenReturn(Optional.empty());
            assertThatThrownBy(() -> gestor.consultarPerfil(24817)).hasMessage(Mensajes.PERFIL_NO_DISPONIBLE);
        }

        @Test
        void cu06ModificaLaContrasena() {
            when(alumnoDAO.buscarPorId(24817)).thenReturn(Optional.of(camila));
            gestor.modificarContrasena(24817, new CambioContrasenaDTO("Camila2026", "Camila2027", "Camila2027"));
            assertThat(hasher.verificar("Camila2027", camila.getContrasenaHash())).isTrue();
            verify(alumnoDAO).actualizar(camila);
        }

        @Test
        void cu06Alt5ContrasenaActualIncorrecta() {
            when(alumnoDAO.buscarPorId(24817)).thenReturn(Optional.of(camila));
            ReglaNegocioException e = regla(() -> gestor.modificarContrasena(24817,
                    new CambioContrasenaDTO("Otra2026", "Camila2027", "Camila2027")));
            assertThat(e).hasMessage(Mensajes.CONTRASENA_ACTUAL_INCORRECTA);
            assertThat(hasher.verificar("Camila2026", camila.getContrasenaHash())).isTrue();
        }

        @Test
        void cu06Alt4FormatoAntesDeVerificarLaActual() {
            ReglaNegocioException e = regla(() -> gestor.modificarContrasena(24817,
                    new CambioContrasenaDTO("", "Camila 2027", "Camila2027")));
            assertThat(e.getTipo()).isEqualTo(TipoError.VALIDACION);
            assertThat(e.getErrores()).containsEntry("contrasenaActual", Mensajes.OBLIGATORIO)
                    .containsEntry("nuevaContrasena", "No debe contener espacios.")
                    .containsEntry("confirmacion", Mensajes.CONTRASENAS_NO_COINCIDEN);
            verify(alumnoDAO, never()).buscarPorId(eq(24817));
        }
    }
}
