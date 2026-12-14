package utnopina.infraestructura.importacion;

import java.util.List;
import java.util.Optional;
import utnopina.dto.CarreraDTO;
import utnopina.servicios.IGestorCarrera;

/** Columna {@code nombre}. */
public class ImportadorCarreras extends ImportadorDatos {

    private final IGestorCarrera gestor;

    /**
     * @param gestor gestor de carreras (CU19)
     */
    public ImportadorCarreras(IGestorCarrera gestor) {
        this.gestor = gestor;
    }

    @Override
    protected List<String> columnasRequeridas() {
        return List.of("nombre");
    }

    @Override
    protected Optional<String> validarFila(Fila f) {
        return Optional.empty();
    }

    @Override
    protected void registrarFila(Fila f) {
        gestor.darDeAlta(new CarreraDTO(null, f.get("nombre"), null));
    }
}
