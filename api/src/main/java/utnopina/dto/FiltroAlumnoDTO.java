package utnopina.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Criterios de búsqueda de alumnos (CU14). Todos son opcionales: sin criterios se listan todos.
 */
public class FiltroAlumnoDTO {

    @Min(value = 1, message = "Ingresá un número entero de 1 a 99999.")
    @Max(value = 99999, message = "Ingresá un número entero de 1 a 99999.")
    private Integer legajo;

    @Pattern(regexp = "^[0-9]{8}$", message = "Ingresá 8 dígitos, sin puntos.")
    private String dni;

    @Size(max = 100, message = "Máximo 100 caracteres.")
    private String apellido;

    private Long idCarrera;

    /** {@code ACTIVO}, {@code INACTIVO} o vacío/{@code TODOS} para no filtrar. */
    @Pattern(regexp = "^(ACTIVO|INACTIVO|TODOS)?$", message = "El estado debe ser Activo, Inactivo o Todos.")
    private String estado;

    @Min(value = 0, message = "La página no puede ser negativa.")
    private int pagina;

    /** Crea un filtro vacío (primera página, sin criterios). */
    public FiltroAlumnoDTO() {
    }

    /** @return legajo exacto a buscar */
    public Integer getLegajo() {
        return legajo;
    }

    /** @param legajo legajo exacto a buscar */
    public void setLegajo(Integer legajo) {
        this.legajo = legajo;
    }

    /** @return DNI exacto a buscar */
    public String getDni() {
        return dni;
    }

    /** @param dni DNI exacto a buscar */
    public void setDni(String dni) {
        this.dni = dni;
    }

    /** @return texto contenido en el apellido */
    public String getApellido() {
        return apellido;
    }

    /** @param apellido texto contenido en el apellido */
    public void setApellido(String apellido) {
        this.apellido = apellido;
    }

    /** @return carrera asociada */
    public Long getIdCarrera() {
        return idCarrera;
    }

    /** @param idCarrera carrera asociada */
    public void setIdCarrera(Long idCarrera) {
        this.idCarrera = idCarrera;
    }

    /** @return estado buscado */
    public String getEstado() {
        return estado;
    }

    /** @param estado estado buscado */
    public void setEstado(String estado) {
        this.estado = estado;
    }

    /** @return número de página (desde 0) */
    public int getPagina() {
        return pagina;
    }

    /** @param pagina número de página (desde 0) */
    public void setPagina(int pagina) {
        this.pagina = pagina;
    }
}
