# STATUS — Persona 3 (Catálogo del proveedor: servicios, insumos y multimedia)

Rama: `persona3-catalogo` (creada sobre `persona1-auth-sesion`, que a su vez está sobre `persona2-bd-perfiles-excepciones`). **Commits solo locales, sin push.**
Críticas: `#06 #08 #09 #11 #14 #28 #41 #43 #44 #45 #46 #47 #49 #50 #52 #53 #54 #55 #100`.

## Cómo preparar y correr esta rama

### 1. Traer la rama
```
git fetch origin
git checkout persona3-catalogo
```

### 2. Base de datos limpia (recomendado antes de probar)
Borra la base y la recrea con `database/schema.sql`, que trae todas las tablas, llaves foráneas y `CHECK`. **Se pierden los datos de prueba anteriores.** Usuario y clave por defecto del backend: `root` / `root` (si los tuyos son otros, ver paso 4).

**Opción A — MySQL Workbench (Windows, Mac o Linux)**
1. Abre Workbench y entra a tu conexión local (`localhost:3306`).
2. Abre una pestaña SQL nueva (icono **SQL+** o *File → New Query Tab*), pega esto y ejecútalo con el **rayo** ⚡:
   ```sql
   DROP DATABASE IF EXISTS bienestar_en_casa;
   CREATE DATABASE bienestar_en_casa CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   ```
3. *File → Open SQL Script…* → elige `database/schema.sql` de la carpeta del proyecto → ejecútalo con el **rayo** ⚡.
4. En el panel *Schemas* pulsa **refrescar** 🔄: debe aparecer `bienestar_en_casa` con sus tablas.

**Opción B — Windows, CMD (desde la carpeta raíz del proyecto)**
```
mysql -u root -p -e "DROP DATABASE IF EXISTS bienestar_en_casa; CREATE DATABASE bienestar_en_casa CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
mysql -u root -p bienestar_en_casa < database\schema.sql
```
Si dice que `mysql` no se reconoce, usa la ruta completa: `"C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe"` en lugar de `mysql`.

**Opción C — Windows, PowerShell** (PowerShell no acepta `<`):
```
mysql -u root -p -e "DROP DATABASE IF EXISTS bienestar_en_casa; CREATE DATABASE bienestar_en_casa CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
Get-Content database\schema.sql | mysql -u root -p bienestar_en_casa
```

**Opción D — Linux / Mac** (en MariaDB se puede usar `mariadb` en vez de `mysql`):
```
mysql -u root -p -e "DROP DATABASE IF EXISTS bienestar_en_casa; CREATE DATABASE bienestar_en_casa CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
mysql -u root -p bienestar_en_casa < database/schema.sql
```

**Si no quieres borrar tus datos:** ejecuta en orden las migraciones que tu base aún no tenga (ver la sección de migraciones de este archivo) y arranca el backend.

### 3. Archivo `.env` (correo de recuperación)
En la raíz del proyecto crea `.env` (no se sube a git) con:
```
MAIL_USERNAME=correo-del-proyecto@gmail.com
MAIL_PASSWORD=clave-de-aplicacion
```
Pide los valores reales por el grupo. Sin `.env` todo funciona, solo que el correo de recuperación no llega (el backend no falla).

### 4. Backend (puerto 8080)
**Windows PowerShell** (desde la raíz del proyecto):
```
Get-Content .env | ForEach-Object { $n, $v = $_ -split '=', 2; Set-Item "env:$n" $v }
cd backend
.\mvnw.cmd spring-boot:run
```
**Windows CMD:**
```
for /f "tokens=1,* delims==" %a in (.env) do set %a=%b
cd backend
mvnw.cmd spring-boot:run
```
**Linux / Mac:**
```
cd backend && set -a && source ../.env && set +a && ./mvnw spring-boot:run
```
Si tu MySQL no usa `root`/`root`, antes de arrancar define `DB_USER` y `DB_PASSWORD` (PowerShell: `$env:DB_PASSWORD="tu_clave"`; CMD: `set DB_PASSWORD=tu_clave`; Linux: `export DB_PASSWORD=tu_clave`). Listo cuando aparezca `Started BackendApplication`.

### 5. Frontend (puerto 5173), en otra terminal
```
cd frontend
npm install
npm run dev
```
Abre **http://localhost:5173**. Si ya tenías otro backend o frontend corriendo de otra carpeta, ciérralo antes (Ctrl+C en su terminal), o el puerto quedará ocupado.

### 6. Verificar sin navegador (opcional)
```
cd backend && ./mvnw test        (Windows: .\mvnw.cmd test)
npm --prefix frontend run check
```

### Migraciones de esta rama
- `008_multimedia_orden.sql`: agrega `multimedia.orden` y lo inicializa por nombre.
- `007_catalogo_servicios.sql`: estados `A`/`I` → `ACTIVO`/`INACTIVO`, nombre de servicio a 80 caracteres, renombra duplicados de un mismo proveedor (agrega un sufijo) y crea `uk_servicios_proveedor_nombre` y `chk_servicio_estado`.
- Si tu base viene de antes, corre también `005` y `006` (ramas de Persona 2 y Persona 1).

## Estado por crítica

| # | Estado | Qué se hizo |
|---|---|---|
| #06 | Hecho | También se revisan los nombres de insumos y de fotos/videos. Lista de términos médicos/clínicos/invasivos (bótox, toxina, inyección, intravenoso, fisioterapia, clínico, médico, cirugía, anestesia, hialurónico, mesoterapia, etc.). Se revisa nombre y descripción del servicio, sin importar tildes ni mayúsculas → 400 con el campo exacto. |
| #08 | Hecho | Precio entre **$10.000 y $5.000.000 COP**, entero (sin centavos). |
| #09 | Hecho | Nombre del servicio hasta **80** caracteres (también `solicitudes_servicio.servicio_nombre`). Se recortan y colapsan espacios **antes** de validar. |
| #11 | Backend listo | No se puede guardar ni activar un servicio `ACTIVO` si falta título profesional, zonas de atención o al menos un horario de disponibilidad; el mensaje dice qué falta y sugiere guardarlo `INACTIVO`. |
| #14 | Hecho (backend) | Si el servicio está `INACTIVO`, el proveedor ya no puede **aceptar** ni **proponer otro horario** para sus solicitudes (409 con mensaje que sugiere rechazarla). El cliente que tiene una solicitud de ese servicio sí puede seguir viendo su ficha en el catálogo (antes daba 404). |
| #28 | Hecho | Duración entre 30 y 360 minutos y múltiplo de 30. |
| #41 | Backend listo | Un proveedor no puede tener dos servicios con el mismo nombre (sin importar mayúsculas, tildes ni espacios) → 409. Constraint `uk_servicios_proveedor_nombre` en BD. |
| #43 | Hecho | Botones ↑ ↓ en cada foto/video; el primero se marca como **Portada**. Nueva columna `multimedia.orden`; los recursos se listan en el orden que define el proveedor (también en la ficha pública). Nuevo `PUT /api/services/{id}/multimedia/orden` con la lista de ids. Migración `008`. |
| #44 | Hecho | Botón **Editar** en cada insumo y foto/video (edición en la misma fila). Nuevos `PUT /api/services/{id}/insumos/{insumoId}` y `PUT /api/services/{id}/multimedia/{multimediaId}` con las mismas validaciones que al crear. |
| #45 | Hecho | **Desactivar** un servicio y **Eliminar** un insumo o foto/video piden confirmación en la misma fila ("Sí, desactivar/eliminar" / "Cancelar/No"). |
| #46 | Hecho | Nombres de servicio, insumo y recurso multimedia: mínimo 3 caracteres y con letras (ya no se aceptan `"."`, `"1"` ni `"?"`). |
| #47 | Hecho | Descripción obligatoria, entre 20 y 200 caracteres. |
| #49 | Hecho | Los nombres de insumo colapsan espacios internos antes de comparar (`Aceite  esencial` = `Aceite esencial`) y se ignoran tildes y mayúsculas. Máximo 30 insumos por servicio. |
| #50 | Hecho | Vista previa al pegar la URL: si la imagen o el video no cargan (página HTML, 404) avisa en magenta. Al comparar URLs se ignoran mayúsculas del dominio, `?parámetros` y `#fragmentos` (`HTTPS://EJEMPLO.COM/foto.jpg?v=1` = `https://ejemplo.com/foto.jpg`). El dominio se guarda en minúscula. Máximo 10 recursos por servicio. |
| #52 | Hecho en PR #68 | `DataIntegrityViolationException` responde 409 con mensaje limpio, sin nombres de constraints. |
| #53 | Hecho | Las reglas de URL están en `frontend/src/lib/multimedia.ts` y las usan el panel de insumos/medios y la ficha del servicio (`esUrlHttpSegura` ahora exige `https://`). Solo se aceptan enlaces `https://`. Videos: `.mp4 .webm .ogg .ogv .m4v .mov` (iguales a los que reproduce la ficha); fotos: `.jpg .jpeg .png .webp`. |
| #54 | Hecho | "Mis Servicios": buscador por nombre, filtro Todos/Activos/Inactivos y contadores (total, activos, mostrados). Contadores de caracteres en nombre (n/80) y descripción (n/200). El mensaje de Activar/Desactivar aparece **dentro de la tarjeta** del servicio; al pulsar Editar la página sube al formulario. Los mensajes del formulario aparecen junto al botón Publicar/Guardar. |
| #55 | Hecho | Campos vacíos dicen "es obligatorio" (no "debe ser entero positivo"). Al editar otro servicio se cierra el panel de insumos del anterior. Tras publicar, se abre automáticamente su panel de insumos y fotos y el mensaje lo indica. |
| #100 | Hecho | La respuesta del servicio convierte estados legados `A`/`I` a `ACTIVO`/`INACTIVO`; la migración 007 los corrige en BD y agrega `CHECK` de estado. |

## Decisiones tomadas
- **Precio (#08):** rango $10.000–$5.000.000 COP sin centavos. La BD conserva el `CHECK (precio > 0)` original para no romper datos legados; el rango se valida en DTO y formulario.
- **Duración (#28):** 30–360 min en múltiplos de 30, solo en DTO y formulario (no se agregó `CHECK` en BD por los datos legados).
- **Descripción (#47):** mínimo 20 caracteres. Los servicios viejos sin descripción siguen visibles, pero al editarlos hay que escribir una.
- **Perfil completo (#11):** "completo" = título profesional + al menos una zona + al menos un horario disponible (`tipo = D`).
- **Términos médicos (#06):** lista fija en `ReglasCatalogo.java` (backend). Es una lista negra: puede haber términos no cubiertos; se puede ampliar fácilmente.
- **Inactivar con solicitudes (#14):** se permite inactivar un servicio aunque tenga solicitudes; las pendientes ya no se pueden aceptar (el proveedor las rechaza) y las aceptadas se mantienen. Toca `SolicitudServicioServiceImpl` (Persona 5/6) y `ExploracionServiceImpl` (Persona 4).
- **Validar que la URL exista (#50):** no se hace una petición `HEAD` desde el backend (abriría la puerta a que el servidor haga peticiones a direcciones arbitrarias y falla sin internet). En su lugar, el formulario muestra una vista previa y avisa si la foto o el video no cargan.
- **Límites:** 30 insumos y 10 fotos/videos por servicio.
- **URLs `http://` existentes:** siguen mostrándose, pero al editarlas hay que cambiarlas a `https://`.
- **Eliminar servicios (#54):** no se agregó `DELETE`. Un servicio puede tener solicitudes asociadas (las FK lo impiden y se perdería el historial); la forma de retirarlo es **Desactivar**.
- **Commits combinados:** las críticas de servicios en backend comparten DTO y servicio, así que van en un commit.

## Pendientes y coordinación

## Pasos de prueba en el navegador
