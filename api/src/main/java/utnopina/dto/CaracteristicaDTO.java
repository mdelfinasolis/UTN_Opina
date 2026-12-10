package utnopina.dto;

import java.util.Arrays;
import java.util.Objects;

/**
 * Resultado de una característica puntuada de 1 a 5 arañas (CU08, paso 3).
 *
 * @param nombre                nombre de la característica (por ejemplo, "Claridad al explicar")
 * @param promedio              promedio con un decimal
 * @param cantidadPorPuntuacion cantidad de respuestas con 1, 2, 3, 4 y 5 arañas (posiciones 0 a 4)
 */
public record CaracteristicaDTO(String nombre, Double promedio, int[] cantidadPorPuntuacion) {

    /**
     * Copia el arreglo para que el DTO no cambie desde afuera.
     *
     * @param nombre                nombre de la característica
     * @param promedio              promedio con un decimal
     * @param cantidadPorPuntuacion cantidad de respuestas por puntuación (5 posiciones)
     */
    public CaracteristicaDTO {
        cantidadPorPuntuacion = cantidadPorPuntuacion == null ? new int[5] : cantidadPorPuntuacion.clone();
    }

    /** @return copia de la cantidad de respuestas por puntuación */
    @Override
    public int[] cantidadPorPuntuacion() {
        return cantidadPorPuntuacion.clone();
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof CaracteristicaDTO c && Objects.equals(nombre, c.nombre)
                && Objects.equals(promedio, c.promedio)
                && Arrays.equals(cantidadPorPuntuacion, c.cantidadPorPuntuacion);
    }

    @Override
    public int hashCode() {
        return Objects.hash(nombre, promedio) * 31 + Arrays.hashCode(cantidadPorPuntuacion);
    }

    @Override
    public String toString() {
        return "CaracteristicaDTO[nombre=" + nombre + ", promedio=" + promedio
                + ", cantidadPorPuntuacion=" + Arrays.toString(cantidadPorPuntuacion) + "]";
    }
}
