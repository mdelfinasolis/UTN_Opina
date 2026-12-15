# Base de datos

- `schema.sql`: crea las 13 tablas del DER con sus claves, restricciones CHECK/UNIQUE e índices únicos parciales.
- `seed.sql`: datos de prueba para ejecutar todos los casos de uso.
- `demo/demo.sql`: datos inventados opcionales para mostrar la aplicación con más contenido. Se carga a mano después del seed y no corre en el arranque automático.

`docker-compose.dev.yml` monta esta carpeta en `/docker-entrypoint-initdb.d`, por lo que ambos scripts se ejecutan
automáticamente la primera vez que se crea el volumen de la base. Para recrear la base desde cero:

```bash
docker compose -f docker-compose.dev.yml down -v
docker compose -f docker-compose.dev.yml up -d
```

También se puede cargar a mano con `psql` (ver el README principal).

`verificacion/` contiene los scripts que comparan el esquema con el DER. Están en una subcarpeta para que `initdb` no los ejecute.
