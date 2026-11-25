# STATUS — Persona 2 (Perfiles, Zonas, BD y Excepciones)

Estado de las críticas asignadas a Persona 2 (`#10 #59 #66 #67 #68 #69 #70 #72 #82 #83 #84 #85 #86 #87 #102`), qué se cambió, qué falta y cómo levantar todo.

Verificado: `./mvnw test` (234 pruebas OK), `npm run check` y `npm run build` sin errores, prueba manual en navegador de registro y ambos perfiles.

---

## 1. Puesta en marcha

### Base de datos nueva (recomendado)
```sql
DROP DATABASE IF EXISTS bienestar_en_casa;
CREATE DATABASE bienestar_en_casa CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```
Luego **una** de estas dos opciones:
- **Con restricciones completas:** `mysql -u root -p bienestar_en_casa < database/schema.sql` y después arrancar el backend.
- **Solo Hibernate:** arrancar el backend con la base vacía. Crea las mismas tablas y columnas, pero **sin** los `CHECK` ni las FK de columnas `String` (solicitudes, servicios, disponibilidad, insumos, multimedia, perfiles).

### Base de datos existente (sin borrarla)
Ejecutar en orden, todas son idempotentes:
1. `database/migration_hu02.sql`
2. `database/migrations/002_catalogo_zonas_atencion.sql`
3. `database/migrations/003_integridad_contenido_servicio.sql`
4. `database/migrations/004_campos_respuesta_solicitud.sql`
5. `database/migrations/005_tercera_forma_normal.sql` (**obligatoria** si la base es anterior a este cambio: Hibernate no borra columnas)

### Arrancar
```bash
cd backend && ./mvnw spring-boot:run
cd frontend && npm install && npm run dev
```
App en http://localhost:5173.

### Si usan MariaDB
La URL por defecto ya incluye `nullDatabaseMeansCurrent=true`. Si definen `DB_URL` propio, **agréguenlo** o Hibernate puede confundir tablas con las de otra base del servidor (era la causa de que no se creara `usuarios`). El aviso `HHH100045 ... Unknown column 'RESERVED'` es inofensivo.

### Verificar antes de entregar
```bash
mvn clean test-compile -f backend/pom.xml
cd backend && ./mvnw test
npm --prefix frontend run check
npm --prefix frontend run build
```

---

## 2. Qué se cambió (por crítica)

| # | Cambio | Archivos principales |
|---|---|---|
| Bug `usuarios` | Hibernate no creaba `usuarios` en MariaDB: el driver no podía leer metadatos y buscaba tablas en todas las bases. Se agregó `nullDatabaseMeansCurrent=true` a la URL. | `application.properties` |
| #82 #83 #84 #87 | `schema.sql` reescrito desde las entidades: todo en minúscula, todas las tablas (incluye `clientes` y las de HU-05), ids `VARCHAR(36)`, `rol` `'C'/'P'`, FK `solicitudes_servicio.cliente_id -> clientes(usuario_id)`, `CHECK` de estado, categoría, rol, día, tipo, `hora_inicio < hora_fin` y `fecha_hora_fin > fecha_hora_inicio`. `usuarios.fecha_creacion` ahora tiene `DEFAULT CURRENT_TIMESTAMP`. | `database/schema.sql`, `Usuario.java`, `SolicitudServicio.java` (`@Table` en minúscula) |
| #84 | Migraciones en minúscula; `002` solo copia datos si existe la tabla heredada; `migration_hu02.sql` ya no falla con `Duplicate column`; `hu05-perfil-proveedor.sql` eliminado (redundante). | `database/migrations/*`, `database/migration_hu02.sql` |
| #85 | `003` borra URLs >500 caracteres **antes** de agregar el `CHECK`. | `003_integridad_contenido_servicio.sql` |
| #72 | Un solo `@RestControllerAdvice` (`exceptions/GlobalExceptionHandler`). Se eliminó `controllers/RegistroExceptionHandler`. JSON único: `timestamp, status, error, message, mensaje, errors`. Nuevos: `ZonasAtencionInvalidasException -> 400`, `DataIntegrityViolationException -> 409` sin detalles SQL; el 500 ya no expone `ex.getMessage()`. El frontend lee `errors`, `mensaje` y `message` con un parser común. | `GlobalExceptionHandler.java`, `ErrorResponseDTO.java`, `frontend/src/lib/api-error.ts`, `auth.ts`, `client.ts`, `provider-profile.ts` |
| #66 #67 | Perfil cliente con `nombres` y `apellidos` separados (máx. 50); ya no se parte el nombre por el último espacio. Dirección máx. 100 y barrio máx. 50, igual que la solicitud. | `ClientProfileRequestDTO`, `ClientProfileResponseDTO`, `ClientServiceImpl`, `Cliente.java`, `ClientProfileView.svelte`, `types/client.ts` |
| #59 | Perfil proveedor muestra el correo (solo lectura) y permite editar nombres, apellidos y teléfono. | `PerfilProveedorRequestDTO`, `PerfilProveedorResponseDTO`, `PerfilProveedorServiceImpl`, `ProviderProfileForm.svelte`, `types/provider-profile.ts` |
| #68 | La descripción ya no se copia a `proveedores.descripcion_perfil` (que además se eliminó en #86). Se guardan 1000 caracteres sin error. | `PerfilProveedorServiceImpl` |
| #69 | `@NotEmpty` en `zonasAtencionIds`; zona inválida o repetida responde 400. | `PerfilProveedorRequestDTO`, `GlobalExceptionHandler` |
| #70 | Experiencia máx. 50 años. El formulario separa error de carga y de guardado (ya no desaparece), tiene `novalidate`, valida con `trim()` y muestra **todos** los errores a la vez. | `PerfilProveedorRequestDTO`, `ProviderProfileForm.svelte` |
| #10 | Sin título se muestra "Perfil sin completar" y se oculta "0 años"; se quitó el texto inventado. El registro guarda `NULL` en vez de `""`/`0`. | `ProviderPublicProfileView.svelte`, `ServiceDetailView.svelte`, `UsuarioServiceImpl` |
| #86 | Eliminadas `proveedores.zona_atencion` (CSV), `proveedores.descripcion_perfil` y `clientes.direccion_principal`. Zonas y descripción se leen de sus tablas normalizadas. La migración `005` traslada los datos antes de borrar. | `Proveedor.java`, `Cliente.java`, `RegistroUsuarioRequestDTO`, `UsuarioServiceImpl`, `ExploracionServiceImpl`, `SolicitudServicioServiceImpl`, `RegistrationForm.svelte`, `types/auth.ts`, `005_tercera_forma_normal.sql` |
| #102 | Quitado `@CrossOrigin` de `PasswordResetController` (CORS ya lo maneja `SecurityConfig`) y comentarios residuales. En `SecurityConfig` no hay regla sombreada en esta versión; no se tocó. | `PasswordResetController`, `EmailService`, `ZonaAtencion`, `pom.xml`, `auth.ts` |
| UX | Los mensajes de error/éxito ahora aparecen junto al botón de enviar en registro y ambos perfiles. | `RegistrationForm.svelte`, `ClientProfileView.svelte`, `ProviderProfileForm.svelte` |

### Cambios de API que afectan a otros
- `GET/PUT /api/clients/profile`: `nombreCompleto` se reemplaza por `nombres` y `apellidos`.
- `PUT /api/providers/profile`: ahora exige `nombres`, `apellidos`, `telefono` y al menos una zona; `aniosExperiencia` 0–50. La respuesta incluye `correo`, `nombres`, `apellidos`, `telefono`.
- `POST /api/auth/register`: ya no existe `zonaAtencion` (texto); se usa `zonasAtencionIds`.
- Errores: siempre `message` y `mensaje` con el mismo texto, más `errors` por campo.
- Pruebas: importar `com.bienestar.backend.exceptions.GlobalExceptionHandler` en lugar de `RegistroExceptionHandler`.

### Archivos de otras personas que se tocaron (avisar)
- Persona 1: `UsuarioServiceImpl`, `RegistrationForm.svelte`, `types/auth.ts`, `PasswordResetController`, `EmailService`.
- Persona 4: `ExploracionServiceImpl`, `ProviderPublicProfileView.svelte`, `ServiceDetailView.svelte`.
- Persona 5/6: `SolicitudServicioServiceImpl` (descripción y zonas del proveedor), `SolicitudServicio.java` (`@Table`).
- Pruebas: `UsuarioServiceTests` (se borraron 3 pruebas de la zona en texto), `ExploracionServiceTests`, `SolicitudServicioServiceTests` y 5 pruebas de controladores (import del handler).

---

## 3. Pendientes (en orden de prioridad)

1. **#82 (resto) — registro disfraza cualquier error de BD como "correo duplicado".** *(archivo de Persona 1)*
   En `UsuarioServiceImpl.registrar`, el `catch (DataIntegrityViolationException)` lanza siempre `CorreoDuplicadoException`.
   **Arreglo:** dentro del `catch`, lanzar `CorreoDuplicadoException` solo si `usuarioRepository.existsByCorreo(correo)` es `true`; si no, relanzar la excepción para que `GlobalExceptionHandler` responda 409 genérico.

2. **#67 (resto) — sugerir comunas del catálogo en `barrioComuna`.**
   **Arreglo:** en `ClientProfileView.svelte` cargar `consultarZonasAtencionPublicas()` y usar un `<datalist>` en el input de barrio (sigue siendo texto libre, máx. 50).

3. **#10 (resto) — ocultar proveedores sin perfil completo.** *(coordinar con Persona 4 y Persona 3 #11)*
   **Arreglo:** en `ExploracionServiceImpl.listarProveedoresDisponibles` y `buscarServicios`, excluir proveedores con `tituloProfesional` vacío o sin zonas; o impedir activar servicios hasta completar el perfil (#11).

4. **#86 (resto) — duplicados de `nombre_completo` y `telefono` en `clientes` y `proveedores`.** *(coordinar con Persona 4/5/6)*
   **Arreglo:** leer nombre y teléfono desde `usuarios` (relación `usuario` ya existe en `Cliente` y `Proveedor`), quitar los campos de las entidades y crear `006_...sql` que haga `DROP COLUMN` con guardas como en `005`. Hay ~10 lecturas en `ExploracionServiceImpl` y `SolicitudServicioServiceImpl`.
   **`motivo_cierre`** junto a `motivo_rechazo`/`motivo_cancelacion`: decisión de Persona 6.

5. **#83 (resto) — prueba automática de DDL real.**
   Testcontainers es una dependencia nueva; `AGENTS.md` exige acordarla antes.
   **Alternativa sin dependencias:** perfil `validate` (`spring.jpa.hibernate.ddl-auto=validate`) ejecutado contra una base creada con `schema.sql` en CI.

6. **#64 (Persona 1) — límites de registro distintos al perfil:** teléfono 15 vs 20 y dirección 60 vs 100 en `RegistroUsuarioRequestDTO` y `RegistrationForm.svelte`. Igualar a 20 y 100.

### Solicitudes de BD de otras personas (las hace Persona 2 en `schema.sql` + nueva migración `006+`)
| Pedido | Persona | Qué agregar |
|---|---|---|
| #09 | 3 | Ampliar `servicios.nombre` (hoy `VARCHAR(30)`) también en `Servicio.java` y `solicitudes_servicio.servicio_nombre`. |
| #41 | 3 | `UNIQUE (proveedores_usuario_id, nombre)` en `servicios` (limpiar duplicados antes). |
| #43 | 3 | Columna `multimedia.orden INT NOT NULL DEFAULT 0` (+ campo en `Multimedia.java`). |
| #17 | 6 | Columna de notas de cierre en `solicitudes_servicio` (no sobrescribir `observaciones`). |
| #101 | 6 | `database/seed.sql` con datos de prueba. |
| #142 (recuperación) | 1 | Columna `usuarios.reset_token_nonce` o timestamp de última solicitud. |

Regla para nuevas migraciones: nombres en minúscula, idempotentes (verificar en `information_schema` antes de `ALTER`), limpiar datos antes de agregar `CHECK`/`UNIQUE`, y reflejar el cambio también en `schema.sql` y en la entidad.
