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

## Verificación
- Backend: 257 pruebas OK, con pruebas nuevas para términos médicos, nombre repetido, perfil incompleto, estados legados, servicio inactivo visible para el cliente con cita, insumos/URLs duplicados, límites, edición y orden.
- Frontend: `npm run check` y `npm run build` sin errores.
- API en vivo (base nueva): servicio ACTIVO sin perfil → 400 con lo que falta; "bótox" → 400; 45 min / $0,01 / descripción corta → 400 con cada campo; nombre de 35 caracteres → 201; nombre repetido con otras mayúsculas/espacios → 409; insumo con doble espacio → 409; URL `http://` → 400; URL repetida con `HTTPS://…?v=1` → 409; video `.mov` → 201; reordenar → 200.

## Pendientes y coordinación
1. **Push y PR:** nada se subió. Esta rama está encima de `persona1-auth-sesion`; el PR debe apuntar a esa rama.
2. **Persona 4:** `ExploracionServiceImpl` ahora recibe `SolicitudServicioRepository` (ficha histórica, #14) y ordena la multimedia por `orden` (#43). `ServiceDetailView` usa `lib/multimedia.ts`.
3. **Persona 5/6:** `SolicitudServicioServiceImpl` bloquea aceptar o contraproponer si el servicio está inactivo (#14). `solicitudes_servicio.servicio_nombre` ahora admite 80 caracteres.
4. **Postman / seed (Persona 6):** los servicios de prueba deben tener descripción de 20+ caracteres, duración múltiplo de 30, precio entero entre 10.000 y 5.000.000, y para publicarlos `ACTIVO` el proveedor necesita título, zona y horario.
5. **Sin DELETE de servicio** (decisión, ver arriba).

## Pasos de prueba en el navegador

### 0. Antes de empezar
Prepara la base limpia y arranca backend y frontend como dice **"Cómo preparar y correr esta rama"** (arriba). Abre **http://localhost:5173**.

### 1. Crear el proveedor
1. **Registrarse** → "Quiero registrarme como" = **Proveedor**. Nombre `Luis`, Apellido `Prov`, Correo `luis@test.com`, Contraseña `ClaveSegura1`, Teléfono `3001112233`, una zona → **Crear cuenta** → **Ir a iniciar sesión** → entra.

### 2. No publicar sin perfil completo (#11)
1. Pestaña **Mis Servicios**. Nombre `Masaje relajante`, Categoría `Masajes Corporales`, Estado **Activo**, Descripción `Masaje de relajación con aceites tibios`, Duración `60`, Tarifa `80000` → **Publicar Servicio en AURA**.
2. ✅ Mensaje junto al botón: "Para publicar un servicio activo completa primero: título profesional, al menos un horario…".
3. Cambia Estado a **Inactivo** y publica. ✅ Se guarda y se abre abajo su panel de **insumos y medios**.

### 3. Validaciones del formulario (#06 #08 #09 #28 #46 #47 #55)
1. Nombre `.`, borra la Descripción, Duración `45`, Tarifa vacía → **Publicar**. ✅ Lista de errores: nombre corto, descripción obligatoria, duración en múltiplos de 30, "La tarifa es obligatoria" (no "entero positivo").
2. Nombre `Aplicación de bótox`, Descripción `Inyección para arrugas de expresión`, Duración `60`, Tarifa `80000` → **Publicar**. ✅ Rechazado: procedimiento médico.
3. Nombre `Limpieza facial profunda hidratante` (35 letras). ✅ El contador muestra `35/80` y se publica.
4. Tarifa `5000`. ✅ "entre $10.000 y $5.000.000".

### 4. Nombre repetido (#41)
1. Crea otro servicio llamado `limpieza  FACIAL profunda hidratante`. ✅ "Ya tienes un servicio llamado…".

### 5. Lista "Mis Servicios" (#54 #45 #55)
1. Escribe en **Buscar** `limpieza` y cambia **Estado** a Inactivos/Activos. ✅ La lista se filtra y arriba dice "n servicios · n activos · mostrando n".
2. Pulsa **Editar** en un servicio. ✅ La página sube al formulario. Si tenías abierto "Gestionar insumos y medios" de otro servicio, se cierra.
3. En un servicio **activo** pulsa **Desactivar**. ✅ Pide confirmación en la tarjeta; **Cancelar** no hace nada; **Sí, desactivar** lo desactiva y el mensaje aparece **en la misma tarjeta**.

### 6. Insumos (#44 #45 #49)
1. En **Gestionar insumos y medios** agrega `Aceite esencial`. Luego `Aceite  esencial` (dos espacios). ✅ "Este insumo ya está agregado".
2. Agrega `1` o `Toxina botulínica`. ✅ Rechazados.
3. **Editar** un insumo → cambia el texto → **Guardar**. ✅ Se actualiza.
4. **Eliminar** → ✅ pregunta "¿Eliminar este insumo?" → **No** no borra; **Sí, eliminar** borra.

### 7. Fotos y videos (#43 #44 #45 #50 #53)
1. Nombre `Foto local`, Foto, URL `http://cdn.x.com/a.jpg` → **Agregar enlace**. ✅ "debe comenzar con https://".
2. URL `https://picsum.photos/id/10/400/300.jpg` (o cualquier imagen https real). ✅ Aparece la **Vista previa**.
3. Pega `https://google.com/noexiste.jpg`. ✅ La vista previa avisa en magenta que no se pudo cargar.
4. Agrega la misma foto escribiendo el dominio en MAYÚSCULAS o con `?v=1` al final. ✅ "Esta URL ya está agregada".
5. Agrega un video `https://…/video.mov`. ✅ Se acepta (antes solo mp4/webm).
6. Con 2 o más recursos usa **↑ / ↓**. ✅ Cambia el orden, el primero dice **Portada** y al recargar (F5) el orden se mantiene.
7. **Editar** un recurso (cambia el nombre) → **Guardar**; **Eliminar** pide confirmación.

### 8. Servicio inactivo con solicitudes (#14) — requiere un cliente
1. Completa el perfil del proveedor (título, zona) y crea un horario en **Disponibilidad**; activa un servicio.
2. Con un cliente, solicita ese servicio (**Solicitar Servicio**).
3. Como proveedor, **Desactiva** el servicio e intenta **Aceptar** la solicitud en **Solicitudes**. ✅ Mensaje: el servicio está inactivo, puedes rechazarla.
4. Como cliente, abre la ficha del servicio desde **Mis Solicitudes**. ✅ Se sigue viendo (antes daba 404).
