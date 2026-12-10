package utnopina.dto;

import java.util.List;
import java.util.function.Function;

/**
 * Página de un listado del administrador: 10 elementos por página (CU14, CU18, CU22 y CU26).
 *
 * @param <T> tipo de los elementos
 */
public class PaginaDTO<T> {

    /** Cantidad de elementos por página definida en las fichas de CU. */
    public static final int TAMANIO = 10;

    private List<T> elementos;
    private int pagina;
    private int tamanio = TAMANIO;
    private long totalElementos;
    private int totalPaginas;

    /** Constructor requerido para la serialización. */
    public PaginaDTO() {
    }

    /**
     * Crea una página.
     *
     * @param elementos      elementos de la página
     * @param pagina         número de página (desde 0)
     * @param totalElementos total de elementos que cumplen el criterio
     */
    public PaginaDTO(List<T> elementos, int pagina, long totalElementos) {
        this.elementos = elementos;
        this.pagina = pagina;
        this.totalElementos = totalElementos;
        this.totalPaginas = (int) ((totalElementos + TAMANIO - 1) / TAMANIO);
    }

    /**
     * Arma una página a partir de la lista completa de resultados, ya ordenada.
     *
     * @param todos     resultados completos
     * @param pagina    página pedida (desde 0)
     * @param conversor conversión de cada elemento a su DTO
     * @param <E>       tipo de origen
     * @param <D>       tipo del DTO
     * @return la página pedida
     */
    public static <E, D> PaginaDTO<D> de(List<E> todos, int pagina, Function<E, D> conversor) {
        List<D> elementos = todos.stream()
                .skip((long) Math.max(pagina, 0) * TAMANIO)
                .limit(TAMANIO)
                .map(conversor)
                .toList();
        return new PaginaDTO<>(elementos, Math.max(pagina, 0), todos.size());
    }

    /** @return elementos de la página */
    public List<T> getElementos() {
        return elementos;
    }

    /** @return número de página (desde 0) */
    public int getPagina() {
        return pagina;
    }

    /** @return tamaño de página (10) */
    public int getTamanio() {
        return tamanio;
    }

    /** @return total de elementos */
    public long getTotalElementos() {
        return totalElementos;
    }

    /** @return total de páginas */
    public int getTotalPaginas() {
        return totalPaginas;
    }
}
