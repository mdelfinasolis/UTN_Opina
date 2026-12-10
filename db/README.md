# Base de datos

- `schema.sql`: crea las 13 tablas del DER con sus claves, restricciones CHECK/UNIQUE e índices únicos parciales.
- `seed.sql`: datos de prueba para ejecutar todos los casos de uso.

`docker-compose.dev.yml` monta esta carpeta en `/docker-entrypoint-initdb.d`, por lo que ambos scripts se ejecutan
automáticamente la primera vez que se crea el volumen de la base. Para recrear la base desde cero:

```bash
docker compose -f docker-compose.dev.yml down -v
docker compose -f docker-compose.dev.yml up -d
```
