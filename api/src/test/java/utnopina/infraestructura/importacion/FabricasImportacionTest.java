package utnopina.infraestructura.importacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import utnopina.servicios.IGestorAlumno;
import utnopina.servicios.IGestorAsignacion;
import utnopina.servicios.IGestorCarrera;
import utnopina.servicios.IGestorCursada;
import utnopina.servicios.IGestorDocente;
import utnopina.servicios.IGestorMateria;
import utnopina.servicios.IGestorPlanEstudio;

/** Pruebas de los «Factory Method» de la importación: {@link LectorArchivoFactory} e {@link ImportadorFactory}. */
class FabricasImportacionTest {

    private final LectorArchivoFactory lectores = new LectorArchivoFactory();

    @ParameterizedTest
    @CsvSource({"alumnos.csv,true", "DOCENTES.XLSX,true", " datos.csv ,true", "datos.xls,false", "datos.txt,false",
                "csv,false"})
    void admiteSoloCsvYXlsx(String nombre, boolean admitido) {
        assertThat(lectores.admite(nombre)).isEqualTo(admitido);
    }

    @Test
    void noAdmiteUnArchivoSinNombre() {
        assertThat(lectores.admite(null)).isFalse();
    }

    @Test
    void creaElLectorSegunLaExtension() {
        assertThat(lectores.crear("a.CSV")).isInstanceOf(LectorCSV.class);
        assertThat(lectores.crear("a.xlsx")).isInstanceOf(LectorExcel.class);
        assertThatThrownBy(() -> lectores.crear("a.txt")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> lectores.crear(null)).isInstanceOf(IllegalArgumentException.class);
    }

    private static final Map<TipoImportacion, Class<? extends ImportadorDatos>> CLASES = Map.of(
            TipoImportacion.ALUMNOS, ImportadorAlumnos.class,
            TipoImportacion.CARRERAS, ImportadorCarreras.class,
            TipoImportacion.MATERIAS, ImportadorMaterias.class,
            TipoImportacion.DOCENTES, ImportadorDocentes.class,
            TipoImportacion.ASOCIACIONES, ImportadorAsociaciones.class,
            TipoImportacion.MATERIAS_EN_CURSO, ImportadorMateriasEnCurso.class,
            TipoImportacion.ASIGNACIONES, ImportadorAsignaciones.class);

    @ParameterizedTest
    @EnumSource(TipoImportacion.class)
    void creaUnImportadorPorTipo(TipoImportacion tipo) {
        ImportadorFactory fabrica = new ImportadorFactory(mock(IGestorAlumno.class), mock(IGestorCarrera.class),
                mock(IGestorMateria.class), mock(IGestorDocente.class), mock(IGestorPlanEstudio.class),
                mock(IGestorCursada.class), mock(IGestorAsignacion.class));

        assertThat(fabrica.crear(tipo)).isInstanceOf(CLASES.get(tipo));
    }
}
