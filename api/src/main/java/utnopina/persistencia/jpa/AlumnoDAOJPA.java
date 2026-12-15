package utnopina.persistencia.jpa;

import jakarta.persistence.EntityManager;
import utnopina.dominio.Alumno;
import utnopina.dto.FiltroAlumnoDTO;
import utnopina.dto.PaginaDTO;
import utnopina.persistencia.dao.AlumnoDAO;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Implementación JPA de {@link AlumnoDAO}. El orden alfabético lo resuelve la collation ICU {@code es-AR}.
 */
public class AlumnoDAOJPA extends GenericDAOJPA<Alumno, Integer> implements AlumnoDAO {

    /**
     * Crea el DAO.
     *
     * @param em administrador de entidades
     */
    public AlumnoDAOJPA(EntityManager em) {
        super(em, Alumno.class);
    }

    @Override
    public Optional<Alumno> buscarPorDni(String dni) {
        return primero(em.createQuery("select a from Alumno a where a.dni = :dni", Alumno.class)
                .setParameter("dni", dni));
    }

    @Override
    public Optional<Alumno> buscarPorCorreo(String correo) {
        return primero(em.createQuery(
                        "select a from Alumno a where lower(a.correoInstitucional) = lower(:correo)", Alumno.class)
                .setParameter("correo", correo == null ? null : correo.trim()));
    }

    @Override
    public List<Alumno> buscar(FiltroAlumnoDTO f) {
        Map<String, Object> parametros = new HashMap<>();
        String jpql = "select a from Alumno a" + condiciones(f, parametros)
                + " order by a.apellido, a.nombre, a.legajo";
        return conParametros(em.createQuery(jpql, Alumno.class), parametros)
                .setFirstResult(Math.max(f.getPagina(), 0) * PaginaDTO.TAMANIO)
                .setMaxResults(PaginaDTO.TAMANIO)
                .getResultList();
    }

    @Override
    public long contar(FiltroAlumnoDTO f) {
        Map<String, Object> parametros = new HashMap<>();
        String jpql = "select count(a) from Alumno a" + condiciones(f, parametros);
        return conParametros(em.createQuery(jpql, Long.class), parametros).getSingleResult();
    }

    /** Arma la cláusula WHERE con los criterios presentes; todos son opcionales (CU14). */
    private static String condiciones(FiltroAlumnoDTO f, Map<String, Object> parametros) {
        StringBuilder where = new StringBuilder(" where 1 = 1");
        if (f.getLegajo() != null) {
            where.append(" and a.legajo = :legajo");
            parametros.put("legajo", f.getLegajo());
        }
        if (tieneTexto(f.getDni())) {
            where.append(" and a.dni = :dni");
            parametros.put("dni", f.getDni().trim());
        }
        if (tieneTexto(f.getApellido())) {
            where.append(" and lower(a.apellido) like :apellido escape '\\'");
            parametros.put("apellido", contiene(f.getApellido()));
        }
        if (f.getIdCarrera() != null) {
            where.append(" and exists (select c.id from Alumno a2 join a2.carreras c"
                    + " where a2 = a and c.id = :idCarrera)");
            parametros.put("idCarrera", f.getIdCarrera());
        }
        estadoFiltro(f.getEstado()).ifPresent(estado -> {
            where.append(" and a.estado = :estado");
            parametros.put("estado", estado);
        });
        return where.toString();
    }
}
