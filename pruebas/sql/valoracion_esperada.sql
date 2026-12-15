-- Valoración esperada de CU08, calculada directamente en SQL (ROUND de numeric redondea la mitad hacia arriba).
-- Variables: :'dni', :c (id de carrera), :m (id de materia).
WITH op AS (
    SELECT o.id
    FROM opinion o
    JOIN carrera_materia cm ON cm.id = o.id_carrera_materia
    WHERE o.dni_docente = :'dni' AND cm.id_carrera = :c AND cm.id_materia = :m
), r AS (
    SELECT r.valor_aranias, r.valor_si_no, p.orden, p.texto, p.tipo, p.caracteristica
    FROM respuesta r
    JOIN pregunta p ON p.id = r.id_pregunta
    WHERE r.id_opinion IN (SELECT id FROM op)
)
SELECT json_build_object(
    'docente', (SELECT apellido || ', ' || nombre FROM docente WHERE dni = :'dni'),
    'materia', (SELECT nombre FROM materia WHERE id = :m),
    'carrera', (SELECT nombre FROM carrera WHERE id = :c),
    'scoringGeneral', (SELECT ROUND(AVG(valor_aranias), 1) FROM r WHERE tipo = 'PUNTUACION'),
    'cantidadOpiniones', (SELECT COUNT(*) FROM op),
    'caracteristicas', (
        SELECT json_agg(json_build_object('nombre', caracteristica, 'promedio', promedio,
                                          'cantidadPorPuntuacion', cantidades) ORDER BY orden)
        FROM (SELECT orden, caracteristica, ROUND(AVG(valor_aranias), 1) AS promedio,
                     json_build_array(COUNT(*) FILTER (WHERE valor_aranias = 1), COUNT(*) FILTER (WHERE valor_aranias = 2),
                                      COUNT(*) FILTER (WHERE valor_aranias = 3), COUNT(*) FILTER (WHERE valor_aranias = 4),
                                      COUNT(*) FILTER (WHERE valor_aranias = 5)) AS cantidades
              FROM r WHERE tipo = 'PUNTUACION' GROUP BY orden, caracteristica) x),
    'preguntasSiNo', (
        SELECT json_agg(json_build_object('pregunta', texto, 'cantidadSi', si, 'cantidadNo', no) ORDER BY orden)
        FROM (SELECT orden, texto, COUNT(*) FILTER (WHERE valor_si_no) AS si, COUNT(*) FILTER (WHERE NOT valor_si_no) AS no
              FROM r WHERE tipo = 'SI_NO' GROUP BY orden, texto) y)
);
