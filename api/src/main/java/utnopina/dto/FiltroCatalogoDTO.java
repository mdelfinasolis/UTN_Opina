package utnopina.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Criterios de búsqueda de carreras (CU18), materias (CU22) y docentes (CU26).
 * Todos son opcionales. {@code texto} se aplica al nombre de la carrera o materia, o al apellido del docente.
 */
public class FiltroCatalogoDTO {

    @Size(max = 150, message = "Máximo 150 caracteres.")
    private String texto;

    @Pattern(regexp = "^[0-9]{8}$", message = "Ingresá 8 dígitos, sin puntos.")
    private String dni;

    private Long idCarrera;

    /** {@code ACTIVO}, {@code INACTIVO} o vacío/{@code TODOS} para no filtrar. */
    @Pattern(regexp = "^(ACTIVO|INACTIVO|TODOS)?$", message = "El estado debe ser Activo, Inactivo o Todos.")
    private String estado;

    @Min(value = 0, message = "La página no puede ser negativa.")
    private int pagina;

    /** Crea un filtro vacío (primera página, sin criterios). */
    public FiltroCatalogoDTO() {
    }

    /** @return texto contenido en el nombre o apellido */
    public String getTexto() {
        return texto;
    }

    /** @param texto texto contenido en el nombre o apellido */
    public void setTexto(String texto) {
        this.texto = texto;
    }

    /** @return DNI exacto (solo docentes) */
    public String getDni() {
        return dni;
    }

    /** @param dni DNI exacto (solo docentes) */
    public void setDni(String dni) {
        this.dni = dni;
    }

    /** @return carrera asociada (solo materias) */
    public Long getIdCarrera() {
        return idCarrera;
    }

    /** @param idCarrera carrera asociada (solo materias) */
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
