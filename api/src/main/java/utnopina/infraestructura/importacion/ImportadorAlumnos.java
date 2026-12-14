package utnopina.infraestructura.importacion;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import utnopina.dto.AlumnoDTO;
import utnopina.servicios.IGestorAlumno;
import utnopina.servicios.Mensajes;

/** Columnas {@code legajo,dni,nombre,apellido,correo_institucional,carreras}; carreras separadas por "|". */
public class ImportadorAlumnos extends ImportadorDatos {

    private final IGestorAlumno gestor;

    /**
     * @param gestor gestor de alumnos (CU15)
     */
    public ImportadorAlumnos(IGestorAlumno gestor) {
        this.gestor = gestor;
    }

    @Override
    protected List<String> columnasRequeridas() {
        return List.of("legajo", "dni", "nombre", "apellido", "correo_institucional", "carreras");
    }

    @Override
    protected Optional<String> validarFila(Fila f) {
        return exigirEntero(f, "legajo", Mensajes.FORMATO_LEGAJO)
                .or(() -> carreras(f).stream()
                        .filter(nombre -> carreraActiva(nombre).isEmpty())
                        .findFirst()
                        .map(nombre -> "carreras: " + Mensajes.CARRERA_ACTIVA_INEXISTENTE.formatted(nombre)));
    }

    @Override
    protected void registrarFila(Fila f) {
        List<Long> ids = carreras(f).stream().map(nombre -> carreraActiva(nombre).orElseThrow()).toList();
        gestor.darDeAlta(new AlumnoDTO(entero(f.get("legajo")).orElse(null), f.get("dni"), f.get("nombre"),
                f.get("apellido"), f.get("correo_institucional"), ids, null, null));
    }

    private static List<String> carreras(Fila f) {
        return Arrays.stream(f.get("carreras").split(SEPARADOR_CARRERAS))
                .map(String::trim)
                .filter(nombre -> !nombre.isEmpty())
                .toList();
    }
}
