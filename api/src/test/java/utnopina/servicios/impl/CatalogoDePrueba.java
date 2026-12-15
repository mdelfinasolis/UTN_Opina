package utnopina.servicios.impl;

import org.springframework.test.util.ReflectionTestUtils;
import utnopina.dominio.Alumno;
import utnopina.dominio.AsignacionDocente;
import utnopina.dominio.Carrera;
import utnopina.dominio.CarreraMateria;
import utnopina.dominio.Docente;
import utnopina.dominio.Materia;
import utnopina.dominio.MateriaEnCurso;

/** Entidades de prueba con id, para los gestores de la administración. */
final class CatalogoDePrueba {

    private CatalogoDePrueba() {
    }

    static <T> T conId(T entidad, Object id) {
        ReflectionTestUtils.setField(entidad, "id", id);
        return entidad;
    }

    static Carrera carrera(long id, String nombre) {
        return conId(new Carrera(nombre), id);
    }

    static Carrera carreraInactiva(long id, String nombre) {
        Carrera c = carrera(id, nombre);
        c.desactivar();
        return c;
    }

    static Materia materia(long id, String nombre) {
        return conId(new Materia(nombre, null), id);
    }

    static Materia materiaInactiva(long id, String nombre) {
        Materia m = materia(id, nombre);
        m.desactivar();
        return m;
    }

    static CarreraMateria asociacion(long id, Carrera c, Materia m, int anio) {
        return conId(new CarreraMateria(c, m, anio), id);
    }

    static Docente docente(String dni, String nombre, String apellido) {
        return new Docente(dni, nombre, apellido);
    }

    static Docente docenteInactivo(String dni, String nombre, String apellido) {
        Docente d = docente(dni, nombre, apellido);
        d.desactivar();
        return d;
    }

    static AsignacionDocente asignacion(long id, Docente d, CarreraMateria cm) {
        return conId(new AsignacionDocente(d, cm, java.time.LocalDate.of(2026, 3, 1)), id);
    }

    static Alumno alumno(int legajo, String nombre, String apellido, Carrera... carreras) {
        Alumno a = new Alumno(legajo, String.valueOf(40000000 + legajo), nombre, apellido,
                nombre.toLowerCase() + "@frsf.utn.edu.ar");
        for (Carrera c : carreras) {
            a.agregarCarrera(c);
        }
        return a;
    }

    static MateriaEnCurso enCurso(long id, Alumno a, CarreraMateria cm) {
        return conId(new MateriaEnCurso(a, cm, java.time.LocalDate.of(2026, 3, 10)), id);
    }
}
