package utnopina.infraestructura.importacion;

import java.util.List;
import java.util.Optional;
import utnopina.dto.DocenteDTO;
import utnopina.servicios.IGestorDocente;

/** Columnas {@code dni,nombre,apellido}. */
public class ImportadorDocentes extends ImportadorDatos {

    private final IGestorDocente gestor;

    /**
     * @param gestor gestor de docentes (CU27)
     */
    public ImportadorDocentes(IGestorDocente gestor) {
        this.gestor = gestor;
    }

    @Override
    protected List<String> columnasRequeridas() {
        return List.of("dni", "nombre", "apellido");
    }

    @Override
    protected Optional<String> validarFila(Fila f) {
        return Optional.empty();
    }

    @Override
    protected void registrarFila(Fila f) {
        gestor.darDeAlta(new DocenteDTO(f.get("dni"), f.get("nombre"), f.get("apellido"), null));
    }
}
