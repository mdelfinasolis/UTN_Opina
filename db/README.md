# Base de datos

- `schema.sql`: crea las 13 tablas del DER con sus claves, restricciones CHECK/UNIQUE e índices únicos parciales.
- `seed.sql`: datos de prueba para ejecutar todos los casos de uso.
- `demo/demo.sql`: datos inventados opcionales (docentes, alumnos, asignaciones y opiniones) para mostrar la aplicación con más contenido. Se carga a mano después de `demo/planes_de_estudio.sql` y no corre en el arranque automático.
- `demo/planes_de_estudio.sql`: carga la carrera Ingeniería Mecánica y completa el plan de estudios (materias y asociaciones, cada una en su año) de las 5 carreras de ingeniería a partir de los planes oficiales 2023 de la FRSF; corrige el año de las asociaciones del seed que no coinciden con el plan y se puede ejecutar más de una vez. También opcional y a mano: completar Civil y Eléctrica rompería el caso de "carrera sin materias" que usan las pruebas de CU07 contra el seed.
- `demo/cuentas_equipo.sql`: renombra el administrador y agrega dos alumnas del equipo. Opcional y a mano por el mismo motivo: las pruebas usan `admin.opina`/`Inicial2026` y el total exacto de alumnos del seed.

`docker-compose.dev.yml` monta esta carpeta en `/docker-entrypoint-initdb.d`, por lo que ambos scripts se ejecutan
automáticamente la primera vez que se crea el volumen de la base. Para recrear la base desde cero:

```bash
docker compose -f docker-compose.dev.yml down -v
docker compose -f docker-compose.dev.yml up -d
```

También se puede cargar a mano con `psql` (ver el README principal).

`verificacion/` contiene los scripts que comparan el esquema con el DER. Están en una subcarpeta para que `initdb` no los ejecute.
