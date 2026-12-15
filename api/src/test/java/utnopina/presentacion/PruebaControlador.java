package utnopina.presentacion;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import utnopina.dominio.Alumno;

/**
 * Base de las pruebas de la capa de presentación: arma un {@link MockMvc} sin contexto de Spring con los
 * controladores reales, gestores simulados con Mockito y el {@link ManejadorGlobalExcepciones} real. Así se
 * prueba el contrato HTTP de cada CU (ruta, código de respuesta, cuerpo y errores por campo) sin base de datos.
 */
abstract class PruebaControlador {

    /** Alumno de la sesión, como lo deja {@link FiltroSesion} en el pedido. */
    protected static final Alumno CAMILA = new Alumno(24817, "44123456", "Camila", "Herrera", "cherrera@frsf.utn.edu.ar");

    /** Conversión de los cuerpos JSON de los pedidos. */
    protected final ObjectMapper json = new ObjectMapper().registerModule(new JavaTimeModule());

    /**
     * @param controladores controladores a probar
     * @return MockMvc con los controladores y el manejador global de excepciones
     */
    protected static MockMvc mvc(Object... controladores) {
        return MockMvcBuilders.standaloneSetup(controladores)
                .setControllerAdvice(new ManejadorGlobalExcepciones())
                .build();
    }

    /**
     * @param objeto cuerpo del pedido
     * @return el objeto en JSON
     */
    protected String aJson(Object objeto) {
        try {
            return json.writeValueAsString(objeto);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
