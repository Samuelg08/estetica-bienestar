# Estética y Bienestar

## Zonas de atención del perfil proveedor

En una instalación nueva, ejecuta `database/schema.sql` en MySQL. Al iniciar el backend, el seeder agrega de forma idempotente las 22 comunas y los 15 corregimientos al catálogo `zonas_atencion`. También puedes partir de una base vacía y dejar que Hibernate cree las tablas; `schema.sql` agrega además las llaves foráneas y restricciones CHECK que Hibernate no genera.

Si la base ya tiene la tabla anterior `zonas_atencion_proveedor`, ejecuta `database/migrations/002_catalogo_zonas_atencion.sql` con la base `bienestar_en_casa` seleccionada. La migración copia las zonas existentes al catálogo y crea las relaciones por ID; conserva intacta la tabla anterior como respaldo. Después, inicia el backend para completar las 37 opciones predeterminadas.

`database/schema.sql` ya incluye las tablas del perfil HU-05 (`perfiles_proveedor`, `zonas_atencion`, `proveedor_zonas_atencion`). En una base existente con datos, usa la migración anterior para trasladar las zonas de texto al catálogo.

El catálogo se consulta en `GET /api/providers/profile/zones` y el perfil se guarda en `PUT /api/providers/profile` con `zonasAtencionIds`. Ambos recursos requieren una sesión autenticada de proveedor.

## Variables de entorno del backend

Antes de iniciar el backend, configura `JWT_SECRET` y `JWT_PASSWORD_RESET_SECRET` con valores aleatorios de al menos 32 bytes cada uno. Para habilitar el envío de correos de recuperación, configura `MAIL_USERNAME` y `MAIL_PASSWORD`; no guardes esos valores en archivos versionados. En despliegues, define `FRONTEND_URL` con el origen público del frontend.

Si tu base se creó antes de la normalización (columnas `proveedores.zona_atencion`, `proveedores.descripcion_perfil` o `clientes.direccion_principal`), ejecuta `database/migrations/005_tercera_forma_normal.sql`. La migración traslada las descripciones al perfil y las direcciones a `direccion_atencion` antes de eliminar esas columnas; Hibernate no elimina columnas por sí solo.

Para tener datos de demostración, después de `schema.sql` ejecuta `database/seed.sql`: crea 2 proveedores (`laura.gomez@demo.com`, `carlos.ruiz@demo.com`) y 2 clientes (`ana.torres@demo.com`, `juan.perez@demo.com`), todos con la contraseña `Demo1234`, más servicios, insumos, fotos, horarios y solicitudes en distintos estados. Se puede ejecutar varias veces sin duplicar datos.
