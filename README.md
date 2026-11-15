# Estética y Bienestar

## Zonas de atención del perfil proveedor

En una instalación nueva, ejecuta `database/schema.sql` en MySQL. Al iniciar el backend, el seeder agrega de forma idempotente las 22 comunas y los 15 corregimientos al catálogo `ZONAS_ATENCION`.

Si la base ya tiene la tabla anterior `ZONAS_ATENCION_PROVEEDOR`, ejecuta `database/migrations/002_catalogo_zonas_atencion.sql` con la base `bienestar_en_casa` seleccionada. La migración copia las zonas existentes al catálogo y crea las relaciones por ID; conserva intacta la tabla anterior como respaldo. Después, inicia el backend para completar las 37 opciones predeterminadas.

`database/hu05-perfil-proveedor.sql` define la estructura actual del perfil HU-05 para instalaciones que aplican ese módulo por separado. En una base existente con datos, usa la migración anterior para trasladar las zonas de texto al catálogo.

El catálogo se consulta en `GET /api/providers/profile/zones` y el perfil se guarda en `PUT /api/providers/profile` con `zonasAtencionIds`. Ambos recursos requieren una sesión autenticada de proveedor.

## Variables de entorno del backend

Antes de iniciar el backend, configura `JWT_SECRET` y `JWT_PASSWORD_RESET_SECRET` con valores aleatorios de al menos 32 bytes cada uno. Para habilitar el envío de correos de recuperación, configura `MAIL_USERNAME` y `MAIL_PASSWORD`; no guardes esos valores en archivos versionados. En despliegues, define `FRONTEND_URL` con el origen público del frontend.
