package utnopina.dto;

import java.util.List;

/**
 * Datos administrativos de un alumno (CU14 a CU17, CU32, CU33 y CU38).
 *
 * <p>En el alta y la modificación se usan {@code idsCarreras}; {@code carreras} (nombres) y {@code estado}
 * son de solo lectura. En la modificación, {@code legajo} y {@code dni} no se modifican (CU16, paso 2).</p>
 *
 * @param legajo              legajo, de 1 a 99999
 * @param dni                 DNI, 8 dígitos
 * @param nombre              nombre
 * @param apellido            apellido
 * @param correoInstitucional correo del dominio @frsf.utn.edu.ar
 * @param idsCarreras         ids de las carreras del alumno
 * @param carreras            nombres de las carreras, en el mismo orden que {@code idsCarreras}
 * @param estado              ACTIVO o INACTIVO
 */
public record AlumnoDTO(Integer legajo, String dni, String nombre, String apellido, String correoInstitucional,
                        List<Long> idsCarreras, List<String> carreras, String estado) {
}
