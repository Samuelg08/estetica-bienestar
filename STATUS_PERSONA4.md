# STATUS — Persona 4 (Exploración pública, detalle y disponibilidad)

Rama: `persona4-exploracion-disponibilidad` (creada sobre `persona3-catalogo` → `persona1-auth-sesion` → `persona2-bd-perfiles-excepciones`). **Commits solo locales, sin push.**
Críticas: `#04 #12 #20 #21 #22 #23 #24 #25 #26 #27 #42 #48 #51 #56 #57 #58 #95`.

## Cómo preparar y correr esta rama

### 1. Traer la rama
```
git fetch origin
git checkout persona4-exploracion-disponibilidad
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
(se completa al avanzar)

## Estado por crítica

| # | Estado | Qué se hizo |
|---|---|---|
| #04 | Hecho | Perfil público y ficha muestran "El teléfono se comparte cuando el proveedor acepte tu solicitud". Backend: El teléfono del proveedor ya no viaja en el perfil público ni en la ficha del servicio (`telefono: null`), salvo para el cliente que tiene una cita **Aceptada** con ese proveedor. |
| #12 | Hecho | En "Solicitar Servicio" el desplegable ya no muestra `Nombre ()` cuando no hay zona. Backend: Catálogo, lista de especialistas y lista del formulario de reserva solo muestran proveedores con servicios activos, al menos una zona y al menos un horario `DISPONIBLE`. |
| #42 | Hecho | Las tarjetas del catálogo muestran la foto de portada (si no carga, se oculta). Cada servicio del catálogo trae `imagenPortadaUrl` (la primera foto según el orden del proveedor). |
| #48 | Hecho | El catálogo carga las categorías desde la API. |
| #48 (backend) | Hecho | Categorías centralizadas en `CategoriasServicio.java` y nuevo `GET /api/catalog/categories` (para cualquier usuario con sesión). La búsqueda por categoría ignora mayúsculas y tildes (`cuidado facial` funciona) y una categoría que no existe responde 400 en vez de `[]`. |
| #51 | Hecho | Si una foto o video de la ficha no carga, se muestra en magenta "⚠️ No se pudo cargar…" en lugar de ocultarlo. La vista previa al pegar el enlace se hizo en Persona 3 (`ServiceComplementaryInfo`). |
| #57 | Hecho | Las búsquedas anteriores se cancelan con `AbortController` (una respuesta lenta ya no pisa la nueva). El contador muestra "N resultados de M en catálogo". |
| #57 (backend) | Hecho | `%` y `_` en la búsqueda se buscan como texto (ya no traen todo el catálogo). |
| #56 | Hecho | Catálogo: filtro por zona, precio máximo y paginación de 9 en 9. Ficha del servicio: botón **Solicitar este servicio** que abre "Solicitar Servicio" con el proveedor y el servicio ya elegidos. |
| #58 | Parcial | La tarjeta ya no repite el nombre del proveedor: arriba muestra su título profesional, sus **años de experiencia** y la duración; abajo "Ofrecido por …". **Falta:** la vista previa del perfil público para el proveedor (ver pendientes). |
| #20 | Hecho | Eliminado el endpoint viejo `POST /api/solicitudes/disponibilidad` (y su método en `SolicitudServicioServiceImpl`); el frontend no lo usaba. La disponibilidad solo se crea por `/api/providers/availability`, que sí valida todo. |
| #21 | Hecho | En el formulario las horas se eligen de una lista cada 30 minutos (00:00, 00:30…). Backend: Las franjas `DISPONIBLE` solo aceptan horas en punto o y media (`08:00`, `08:30`), sin segundos. |
| #22 | Hecho | Duración mínima de una franja: 30 minutos (`09:00–09:05` se rechaza). |
| #23 | Hecho | Al crear o editar una franja que toca a otra del mismo día (`08:00–10:00` + `10:00–12:00`) se fusionan en un solo registro (`08:00–12:00`), así el cálculo de horarios ya ve el bloque completo. |
| #24 | Hecho | No se puede editar ni eliminar una franja si deja fuera de horario una cita `Aceptada` o una solicitud `Pendiente`/`Sugerida` futura (se fusionan franjas contiguas al revisar la cobertura). |
| #25 | Hecho | El calendario del periodo no disponible solo deja elegir desde hoy hasta dentro de un año. Backend: `NO_DISPONIBLE`: no puede empezar en el pasado ni pasar de 1 año desde hoy; tampoco se puede crear si hay citas `Aceptada` **o solicitudes `Pendiente`/`Sugerida`** en esas fechas. |
| #95 | Hecho | Horarios ordenados lunes→domingo y por hora. **Editar** sube al formulario y pone el foco en el primer campo. El botón **Sí** de eliminar se bloquea mientras se borra (no más 404 por doble clic). |
| #26 | Hecho | `DisponibilidadServiceImpl` bloquea la fila de `usuarios` (`findByIdForUpdate`), igual que `SolicitudServicioServiceImpl`, para que aceptar una cita y crear un bloqueo no se crucen. **Además:** los bloqueos (`@Lock`) generaban `FOR UPDATE OF alias`, que **MariaDB no acepta** (error 500 al aceptar solicitudes o crear horarios en MariaDB). Se cambiaron por consultas nativas `SELECT … FOR UPDATE`, válidas en MySQL y MariaDB. |
| #27 | Hecho | Un `PUT` no puede cambiar el tipo (horario semanal ↔ periodo no disponible); hay que eliminar y crear. |

## Decisiones tomadas
- **Paginación y filtros (#56):** se hacen en el navegador sobre los resultados de la búsqueda (el catálogo es pequeño); no se cambió la API a páginas.
- **Categorías en el formulario del proveedor (#48):** `ServiceForm` mantiene la lista tipada en TypeScript (es el mismo conjunto que `CategoriasServicio.java`); el catálogo del cliente la pide a `GET /api/catalog/categories`.
- **Franja mínima (#22):** 30 minutos (igual que la duración mínima de un servicio).
- **Horizonte de bloqueos (#25):** máximo 1 año desde hoy. Al editar un periodo que ya empezó se permite conservar su fecha inicial.
- **Fusión (#23):** se hace al guardar. Las franjas contiguas que ya existían en una base vieja se fusionan la próxima vez que se edite alguna de ellas. El cálculo de horarios en `SolicitudServicioServiceImpl` (Persona 5) no se tocó.

## Pendientes y coordinación
- **Push y PR:** nada se subió. Esta rama está encima de `persona3-catalogo`; el PR debe apuntar a esa rama.
- **Personas 5 y 6:** el cambio de bloqueos a `SELECT … FOR UPDATE` nativo afecta `SolicitudServicioRepository` y `UsuarioRepository`, usados al aceptar y contraproponer.
- **#58 vista previa:** el perfil público ahora es solo para clientes (#74 de Persona 1). Para que el proveedor lo previsualice habría que agregar un `GET /api/providers/profile/preview` (rol PROVEEDOR) que devuelva su propio `DetalleProveedorPublicoDTO`, y un botón en "Mi Perfil" que lo muestre con `ProviderPublicProfileView`.
- **Persona 5:** `SolicitudServicioForm` recibe `proveedorInicialId` y `servicioInicialId` (botón de reservar desde la ficha, #56).
- **Persona 5:** `SolicitudServicioServiceImpl.listarProveedoresDisponibles` ahora filtra proveedores sin servicios activos, zonas u horarios (#12).

## Verificación
- Backend: 263 pruebas OK (nuevas: bloques de 30 min, franja corta, periodos pasados/lejanos, tipo inmutable, cita sin cobertura, categoría sin mayúsculas/inexistente, escape de `%`, teléfono oculto).
- Frontend: `npm run check` y `npm run build` sin errores.
- API en vivo (MariaDB, base nueva): `08:07–11:53` y `09:00–09:05` → 400; `08–10` + `10–12` → un solo registro `08:00–12:00`; periodo desde 2020 o hasta 2099 → 400; cambiar tipo con PUT → 400; proveedor sin título ni servicio no aparece en especialistas y aparece al completar perfil + servicio activo; teléfono público `null`; categoría `cuidado facial` → 200, `Peluqueria` → 400; búsqueda `%` → `[]`.

## Pasos de prueba en el navegador

### 0. Antes de empezar
Prepara la base limpia y arranca backend y frontend como dice **"Cómo preparar y correr esta rama"** (arriba). Abre **http://localhost:5173**.
Crea un **proveedor** (`luis@test.com` / `ClaveSegura1`, teléfono `3001112233`, una zona) y un **cliente** (`ana@test.com` / `ClaveSegura1`, teléfono `3001234567`, dirección `Calle 5 # 10-20`).

### 1. Disponibilidad (#20–#25, #27, #95) — como Luis, pestaña **Disponibilidad**
1. Tipo **Disponible**, día **Lunes**: las listas de **Hora inicial / Hora final** solo ofrecen horas en punto y media. ✅
2. Guarda Lunes `08:00–10:00` y luego Lunes `10:00–12:00`. ✅ Queda **un solo** horario Lunes `08:00–12:00`.
3. Crea horarios en Domingo, Miércoles y Lunes. ✅ La lista sale en orden **Lunes, Martes, Miércoles… Domingo**.
4. Pulsa **Editar** en un horario de abajo. ✅ La página sube al formulario y el cursor queda en el campo **Día**.
5. Tipo **No disponible**: el calendario de **Fecha inicial** no deja elegir días pasados ni más de un año adelante. ✅
6. **Eliminar** un horario → **Sí** (haz doble clic rápido). ✅ Se borra una vez, sin error 404.

### 2. El proveedor aparece en el catálogo solo si puede atender (#12, #11)
1. Como Ana: **Explorar Catálogo** → "especialistas activos" = 0 mientras Luis no tenga título, horario y un servicio activo.
2. Como Luis: **Mi Perfil** → Título `Masajista`, Años `5` → **Guardar**; **Mis Servicios** → crea un servicio **Activo**.
3. Como Ana: **Explorar Catálogo**. ✅ Aparece Luis y su servicio.

### 3. Catálogo (#42 #48 #56 #57 #58)
1. Como Luis, agrega una foto `https://…jpg` al servicio (panel **Gestionar insumos y medios**).
2. Como Ana: **Explorar Catálogo**. ✅ La tarjeta muestra la **foto** arriba, el título "Masajista · 5 años exp. · 60 min" y el nombre de Luis **una sola vez** ("Ofrecido por").
3. Busca `%`. ✅ "0 resultados de N en catálogo" (antes traía todo).
4. Pulsa varias categorías rápido. ✅ Siempre queda el resultado de la última que pulsaste.
5. Usa **Zona** y **Precio máximo** (`50000`). ✅ Filtra; si hay más de 9 servicios aparecen **← Anterior / Siguiente →**.

### 4. Ficha del servicio y teléfono (#04 #51 #56)
1. Abre **Ver detalle** de un servicio. ✅ En vez del teléfono dice "El teléfono se comparte cuando el proveedor acepte tu solicitud".
2. Si una foto del servicio tiene un enlace roto, ✅ aparece "⚠️ No se pudo cargar esta foto…".
3. Pulsa **Solicitar este servicio**. ✅ Abre **Solicitar Servicio** con Luis y el servicio ya elegidos.
4. Envía la solicitud; como Luis, **Solicitudes** → **Aceptar**. Como Ana, vuelve a la ficha o al perfil de Luis. ✅ Ahora sí se ve el teléfono.

### 5. Cita protegida (#24)
1. Con la solicitud **Aceptada** del paso anterior, como Luis ve a **Disponibilidad** e intenta **Eliminar** el horario de ese día. ✅ "Hay una cita o solicitud activa el … que quedaría fuera de tu horario".
2. Intenta crear un periodo **No disponible** que cubra ese día. ✅ Rechazado por la cita.
