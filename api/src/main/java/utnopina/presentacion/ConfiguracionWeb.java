package utnopina.presentacion;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;
import utnopina.infraestructura.seguridad.GestorSesion;

/**
 * Configuración HTTP de la API: CORS para el frontend, registro de {@link FiltroSesion} y documentación OpenAPI.
 */
@Configuration
public class ConfiguracionWeb {

    private static final String ESQUEMA_SESION = "sesion";

    /**
     * Filtro CORS. Va antes que {@link FiltroSesion} para que también las respuestas 401 y 403
     * lleven los encabezados CORS y el frontend pueda leerlas.
     *
     * @param origenes orígenes permitidos, separados por coma ({@code app.cors.origenes})
     * @return el registro del filtro
     */
    @Bean
    public FilterRegistrationBean<CorsFilter> filtroCors(@Value("${app.cors.origenes}") String origenes) {
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOrigins(Arrays.stream(origenes.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList());
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        cors.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource fuente = new UrlBasedCorsConfigurationSource();
        fuente.registerCorsConfiguration("/api/**", cors);
        FilterRegistrationBean<CorsFilter> registro = new FilterRegistrationBean<>(new CorsFilter(fuente));
        registro.setOrder(Ordered.HIGHEST_PRECEDENCE);
        return registro;
    }

    /**
     * Registra el filtro de sesión para las rutas de la API.
     *
     * @param sesiones registro de sesiones
     * @param json     serializador JSON de Spring
     * @return el registro del filtro
     */
    @Bean
    public FilterRegistrationBean<FiltroSesion> filtroSesion(GestorSesion sesiones, ObjectMapper json) {
        FilterRegistrationBean<FiltroSesion> registro = new FilterRegistrationBean<>(new FiltroSesion(sesiones, json));
        registro.addUrlPatterns("/api/*");
        registro.setOrder(Ordered.HIGHEST_PRECEDENCE + 10);
        return registro;
    }

    /**
     * Documentación OpenAPI con el esquema de autenticación por token de sesión.
     *
     * @return la definición OpenAPI
     */
    @Bean
    public OpenAPI documentacion() {
        return new OpenAPI()
                .info(new Info().title("UTN Opina API").version("1.0")
                        .description("API REST de UTN Opina (UTN FRSF). Las rutas protegidas usan el token que devuelve el ingreso: "
                                + "Authorization: Bearer <token>."))
                .components(new Components().addSecuritySchemes(ESQUEMA_SESION,
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer")))
                .addSecurityItem(new SecurityRequirement().addList(ESQUEMA_SESION));
    }
}
