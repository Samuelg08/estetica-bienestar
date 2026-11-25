# STATUS — Persona 5 (Creación de solicitudes, slots, Dark Neon y zona horaria)

Rama: `persona5-solicitudes-slots` (creada sobre `persona4-exploracion-disponibilidad` → `persona3-catalogo` → `persona1-auth-sesion` → `persona2-bd-perfiles-excepciones`). **Commits solo locales, sin push.**
Críticas: `#07 #13 #29 #30 #31 #32 #33 #34 #40 #88 #89 #90 #91 #97 #98`.

> Nota: Samuel tiene una rama sin fusionar (`fix/hu12-ui-timezone`) que toca estos mismos archivos (HU-12, Dark Neon, zona horaria). Coordinar antes de fusionar.

## Cómo preparar y correr esta rama

### 1. Traer la rama
```
git fetch origin
git checkout persona5-solicitudes-slots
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
Ninguna nueva.

## Estado por crítica

| # | Estado | Qué se hizo |
|---|---|---|
| #29 | Hecho | `crearSolicitud` bloquea la fila del proveedor (`SELECT … FOR UPDATE`) antes de validar, así un doble clic no crea dos solicitudes en el mismo horario. |
| #30 | Hecho | Un cliente no puede tener dos citas/solicitudes activas que se crucen, ni más de **3** solicitudes pendientes/sugeridas a la vez. |
| #32 | Hecho | `slots-disponibles` rechaza servicios inactivos. Antelación mínima de **60 minutos** al crear y al listar horarios. |
| #33 | Hecho | Al calcular horarios se consideran también las citas del día anterior (margen después de medianoche). |
| #40 | Hecho | `GET /api/solicitudes/proveedores` carga servicios activos, proveedores, perfiles y horarios por lote (4 consultas en total, antes 2–3 por proveedor) y toma el nombre de `Proveedor.getNombreCompleto()`, igual que el catálogo. |
| #07 | Hecho | `direccion` y `barrio` deben contener letras (backend 400 y validación en el formulario). Si el barrio escrito no coincide con las zonas del proveedor aparece un **aviso orientativo** que no bloquea el envío (respeta HU-005 CA-4 / HU-012 CA-9). |
| #13 | Hecho | El resumen del servicio elegido muestra sus **insumos** y cuántas fotos/videos tiene su ficha (los lee de `GET /api/catalog/services/{id}`). |
| #31 | Hecho | El resumen explica que entre citas hay un margen estándar de 30 minutos para desplazarse y sugiere coordinar en observaciones si el cliente está lejos. |
| #88 | Hecho | `SolicitudServicioForm`, `CalendarPicker` y `ClockPicker` pasan de los colores claros (marfil, cobre, verde/ámbar pastel, `font-editorial`) a los tokens Dark Neon de `AGENTS.md` (172 clases reemplazadas). |
| #90 | Hecho | El punto turquesa solo aparece en días con horario `DISPONIBLE`; los días de periodos `NO_DISPONIBLE`, sin horario o fuera de los 90 días se ven tachados y no se pueden elegir; **Hoy** solo selecciona hoy si se puede reservar. |
| #91 | Hecho | Al cambiar de proveedor se cancela la carga anterior (`AbortController`) y se limpian fecha, hora, mensajes y el mes visual del calendario. Lo mismo al cambiar de servicio (insumos). |
| #89 | Hecho | En modo oscuro `app.css` pintaba éxito (`#35D6D0`) y error (`#FF5597`) del mismo lila `#AAB4FF`; ahora cada uno conserva su color (turquesa / magenta), con variantes `/10`, `/15`, `/40`… cubiertas en ambos temas. El fondo detrás de la ficha del servicio usa `bg-black/60` para que siga oscuro en el tema claro. |
| #97 | Hecho | Badge magenta con el número de solicitudes **Pendientes** en "Solicitudes" (proveedor) y de contrapropuestas **Sugeridas** en "Mis Solicitudes" (cliente); se actualiza al cambiar de pestaña. El banner dice "22 comunas y 15 corregimientos" en vez de zonas inventadas. La barra autenticada es un `<nav>`; Solicitar Servicio, Mis Solicitudes y Solicitudes recibidas tienen `<h1>`. `index.html` usa `/favicon.svg`. |
| #98 | Hecho | El backend fija `America/Bogota` como zona de la JVM al arrancar (`BackendApplication`), en el JDBC (`serverTimezone=America/Bogota`) y en Jackson. "Mis Solicitudes" ahora interpreta y muestra las fechas en hora de Bogotá con `frontend/src/lib/fecha.ts` (las vistas del proveedor ya lo hacían). |
| #34 | Hecho | Solo se puede reservar dentro de los próximos **90 días** (crear y listar horarios). |

## Decisiones tomadas
- **Zona horaria (#98):** en vez de inyectar un `Clock` en todos los servicios (decenas de `LocalDateTime.now()`), se fija la zona por defecto de la JVM al arrancar; el efecto es el mismo y el cambio es mínimo. Si usas tu propio `DB_URL`, cambia `serverTimezone=UTC` por `serverTimezone=America/Bogota`.
- Antelación mínima 60 min, horizonte 90 días, máximo 3 solicitudes abiertas por cliente (constantes en `SolicitudServicioServiceImpl`).

## Pendientes y coordinación
**No alcanzó el tiempo (límite de uso)**. Faltan, en orden sugerido:

## Pasos de prueba en el navegador
Prepara la base y arranca como dice "Cómo preparar y correr esta rama". Con un proveedor completo (título, zona, horario, servicio activo) y un cliente:
1. **Solicitar Servicio** para hoy dentro de 30 minutos. ✅ No aparece ese horario (antelación 60 min).
2. Elige una fecha a más de 90 días. ✅ No hay horarios.
3. Crea 3 solicitudes pendientes; intenta una 4.ª. ✅ "Puedes tener máximo 3 solicitudes pendientes…".
4. Intenta reservar otro proveedor a la misma hora de una cita tuya. ✅ "Ya tienes otra cita o solicitud activa…".
