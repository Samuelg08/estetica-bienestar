# Refactor: nombres de tabla en minúscula (compatibilidad Linux)

MySQL/MariaDB en Linux distingue mayúsculas/minúsculas en nombres de tabla.
`database/schema.sql` ya crea las tablas en minúscula, pero las entidades JPA
apuntaban a nombres en MAYÚSCULA, lo que rompe `ddl-auto=validate` en Linux.

## Entidades (backend/src/main/java/com/bienestar/backend/entities/)

| Archivo | Antes | Después |
|---|---|---|
| Cliente.java | `@Table(name = "CLIENTES")` | `@Table(name = "clientes")` |
| PerfilProveedor.java | `@Table(name = "PERFILES_PROVEEDOR")` | `@Table(name = "perfiles_proveedor")` |
| Proveedor.java | `@Table(name = "PROVEEDORES")` | `@Table(name = "proveedores")` |
| Servicio.java | `@Table(name = "SERVICIOS")` | `@Table(name = "servicios")` |
| Usuario.java | `@Table(name = "USUARIOS")` | `@Table(name = "usuarios")` |
| ZonaAtencion.java | `@Table(name = "ZONAS_ATENCION_PROVEEDOR")` | `@Table(name = "zonas_atencion_proveedor")` |

## Documentación (solo menciones de nombres de tabla)
- docs/GUIA_DESARROLLO.md: `USUARIOS`, `PROVEEDORES`, `SERVICIOS`, `CLIENTES` -> minúscula
- auditoria_arquitectura.md: `USUARIOS`, `CLIENTES`, `PROVEEDORES`, `SERVICIOS` -> minúscula

## No modificado (a revisar)
Nombres de COLUMNA con mayúsculas mezcladas: `USUARIO_id` (clientes, proveedores)
y `PROVEEDORES_USUARIO_id` (servicios). Las columnas NO son sensibles a
mayúsculas en MySQL, así que no rompen en Linux; se dejaron igual en entidades
y en schema.sql para no tocar el esquema. Si quieres uniformidad, se pueden
pasar a `usuario_id` / `proveedores_usuario_id` en ambos lados.

`database/*.sql`, repositorios (JPQL usa nombres de entidad), tests y
`application.properties` ya estaban bien; no requirieron cambios.
