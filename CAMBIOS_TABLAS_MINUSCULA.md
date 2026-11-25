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
| ZonaAtencion.java | `@Table(name = "ZONAS_ATENCION")` | `@Table(name = "zonas_atencion")` |

## Documentación (solo menciones de nombres de tabla)
- docs/GUIA_DESARROLLO.md: `USUARIOS`, `PROVEEDORES`, `SERVICIOS`, `CLIENTES` -> minúscula
- auditoria_arquitectura.md: `USUARIOS`, `CLIENTES`, `PROVEEDORES`, `SERVICIOS` -> minúscula

## Columnas
Las entidades declaran columnas como `USUARIO_id` (clientes, proveedores),
`PROVEEDORES_USUARIO_id` (servicios, disponibilidad) y `SERVICIO_id`
(insumos, multimedia). La estrategia de nombres por defecto de Spring Boot
las convierte a minúscula (`usuario_id`, `proveedores_usuario_id`,
`servicio_id`), igual que las tablas. `database/schema.sql` usa esos nombres
físicos en minúscula para coincidir con lo que genera Hibernate.

La tabla `zonas_atencion_proveedor` es heredada; solo la lee
`database/migrations/002_catalogo_zonas_atencion.sql` si todavía existe.
