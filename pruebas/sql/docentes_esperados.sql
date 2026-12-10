-- Listado esperado de CU07 (paso 6) para una carrera y materia, calculado directamente en SQL.
-- Variables: :c (id de carrera), :m (id de materia). Docentes con alguna asignación (activa o inactiva),
-- por apellido y nombre; scoring y cantidad solo con 3 opiniones o más (RNF15, decisión 25).
SELECT COALESCE(json_agg(json_build_object(
           'dniDocente', d.dni,
           'apellidoYNombre', d.apellido || ', ' || d.nombre,
           'activo', d.estado = 'ACTIVO',
           'scoringGeneral', CASE WHEN s.n >= 3 THEN s.scoring END,
           'cantidadOpiniones', CASE WHEN s.n >= 3 THEN s.n ELSE 0 END,
           'opinionesSuficientes', s.n >= 3)
         ORDER BY d.apellido, d.nombre, d.dni), '[]'::json)
FROM (SELECT DISTINCT a.dni_docente
      FROM asignacion_docente a
      JOIN carrera_materia cm ON cm.id = a.id_carrera_materia
      WHERE cm.id_carrera = :c AND cm.id_materia = :m) x
JOIN docente d ON d.dni = x.dni_docente
CROSS JOIN LATERAL (
      SELECT COUNT(DISTINCT o.id) AS n, ROUND(AVG(r.valor_aranias), 1) AS scoring
      FROM opinion o
      JOIN carrera_materia cm ON cm.id = o.id_carrera_materia
      LEFT JOIN respuesta r ON r.id_opinion = o.id
      WHERE o.dni_docente = d.dni AND cm.id_carrera = :c AND cm.id_materia = :m) s;
