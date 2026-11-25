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
- **Zona horaria (#98):** la JVM arranca en `America/Bogota` y, además, el servicio de solicitudes usa un `Clock` de Bogotá (`config/TimeConfig`, idea de Samuel), así sus reglas de tiempo no dependen de la zona del servidor y se pueden probar con un reloj fijo.
- Antelación mínima 60 min, horizonte 90 días, máximo **3** solicitudes abiertas por cliente (la rama de Samuel usaba 5; se dejó 3 hasta que el equipo decida).

## Integración con la rama `fix/hu12-ui-timezone` (Samuel)
Esa rama atacaba las mismas críticas, pero parte del `main` anterior a los cambios de BD de Persona 2 (#82–#87) y no compila sobre esta cadena. Se conservó esta implementación y se le añadieron sus mejores ideas, con Samuel como coautor del commit:
1. **Bloqueo del cliente y del proveedor en orden fijo** al crear una solicitud: un mismo cliente que envía dos solicitudes a la vez (a proveedores distintos) ya no puede saltarse la regla de citas cruzadas ni el máximo de pendientes.
2. **`Clock` de Bogotá** inyectado en el servicio de solicitudes.
3. **Longitud mínima:** dirección 5 caracteres y barrio o sector 3 (backend y formulario).

No requiere cambios en la base de datos.

## Verificación
- Backend: 266 pruebas OK (nuevas: bloqueo de cliente y proveedor en orden, antelación mínima, horizonte de 90 días, cita propia solapada, máximo 3 pendientes, bloqueo del proveedor al crear).
- Frontend: `npm run check` y `npm run build` sin errores.
- API en vivo (MariaDB): lista de proveedores para reservar OK; horarios desde las 08:00; dirección `123` → 400; cita a 120 días → 400; reserva válida → 201; reserva propia solapada → 400; **aceptar** la solicitud → 200 (antes daba 500 en MariaDB por el bloqueo, ver Persona 4 #26).

## Pendientes y coordinación
1. **Push y PR:** nada se subió. Esta rama está encima de `persona4-exploracion-disponibilidad`; el PR debe apuntar a esa rama.
2. **Rama de Samuel (`fix/hu12-ui-timezone`):** toca los mismos archivos (`SolicitudServicioForm`, `CalendarPicker`, `ClockPicker`, `app.css`, `App.svelte`, `application.properties`, `SolicitudServicioServiceImpl`). Hay que decidir cuál base se usa antes de fusionar.
3. **Persona 6:** las vistas `MisSolicitudesView` y `SolicitudesRecibidasView` ahora tienen `<h1>`, y "Mis Solicitudes" formatea en hora de Bogotá.
4. **Paleta oscura:** `app.css` reemplaza en modo oscuro los tokens Dark Neon por una paleta lila (`#151620`, `#4A559B`…). Solo se corrigieron éxito/error (#89); si el equipo quiere la paleta exacta de `AGENTS.md`, hay que quitar esas reglas `html.dark`.

## Pasos de prueba en el navegador

### 0. Antes de empezar
Prepara la base limpia y arranca como dice **"Cómo preparar y correr esta rama"**. Crea un proveedor (`luis@test.com` / `ClaveSegura1`) con título, zona, un horario y un servicio **Activo**, y un cliente (`ana@test.com` / `ClaveSegura1`, teléfono `3001234567`).

### 1. Colores y calendario (#88 #89 #90)
1. Como Ana: **Solicitar Servicio**. ✅ Todo el formulario se ve oscuro y legible (sin fondos marfil ni pastel).
2. Elige a Luis y abre **Fecha de Atención**. ✅ Solo los días en que Luis atiende tienen punto turquesa; los demás salen tachados y no se pueden pulsar.
3. Como Luis crea un periodo **No disponible** para un día de atención; vuelve como Ana. ✅ Ese día sale tachado.
4. Pulsa **Hoy** un día en que Luis no atiende. ✅ No selecciona la fecha.
5. Provoca un error (por ejemplo, envía sin hora) y luego un envío correcto. ✅ El error es magenta y el éxito turquesa (ya no del mismo color).

### 2. Cambio de proveedor (#91)
1. Elige fecha y hora, y luego cambia a otro proveedor. ✅ Fecha, hora y mensajes se limpian y el calendario vuelve al mes actual.

### 3. Resumen y avisos (#13 #31 #07)
1. Elige el servicio. ✅ El resumen muestra sus **insumos** y el aviso de los 30 minutos de margen entre citas.
2. En **Barrio** escribe una zona que Luis no atiende. ✅ Aparece un aviso orientativo (no bloquea).
3. Dirección `123` → **Enviar**. ✅ "La dirección debe contener letras".

### 4. Reglas de reserva (#29 #30 #32 #34)
1. Elige hoy: ✅ no aparecen horarios que empiecen en menos de 60 minutos.
2. Navega el calendario más de 90 días adelante: ✅ días tachados.
3. Crea una solicitud y luego otra a la misma hora con otro proveedor: ✅ "Ya tienes otra cita o solicitud activa…".
4. Con 3 solicitudes pendientes, intenta una 4.ª: ✅ "Puedes tener máximo 3 solicitudes pendientes…".

- Escribe dirección `Cra` o barrio `El` → **Enviar**. ✅ "La dirección debe tener al menos 5 caracteres." / "El barrio o sector debe tener al menos 3 caracteres."

### 5. Badges y hora (#97 #98)
1. Como Luis: ✅ la pestaña **Solicitudes** muestra un número magenta con las pendientes.
2. Como Luis, **Proponer otro horario** en una solicitud; como Ana: ✅ **Mis Solicitudes** muestra el badge de contrapropuestas.
3. En **Mis Solicitudes** las fechas coinciden con la hora de Cali que elegiste.
4. El banner superior dice "22 comunas y 15 corregimientos" y la pestaña del navegador muestra el ícono de AURA.
