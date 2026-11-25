# STATUS — Persona 6 (Bandejas, contrapropuestas, estados, agenda, Postman y seed)

Rama: `persona6-bandejas-estados` (creada sobre `persona5-solicitudes-slots` → `persona4-exploracion-disponibilidad` → `persona3-catalogo` → `persona1-auth-sesion` → `persona2-bd-perfiles-excepciones`). **Commits solo locales, sin push.**
Críticas: `#01 #02 #03 #15 #16 #17 #18 #19 #35 #36 #37 #38 #39 #92 #93 #94 #99 #101`.

## Cómo preparar y correr esta rama

### 1. Traer la rama
```
git fetch origin
git checkout persona6-bandejas-estados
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

### Datos de demostración
Después de `schema.sql` puedes ejecutar `database/seed.sql` (Workbench: *File → Open SQL Script* → ⚡). Usuarios: `laura.gomez@demo.com`, `carlos.ruiz@demo.com` (proveedores), `ana.torres@demo.com`, `juan.perez@demo.com` (clientes), contraseña `Demo1234`. Trae solicitudes en todos los estados: Pendiente, Aceptada futura, **Aceptada de ayer** (para probar *Completar*, plan 018 E1), Completada, Rechazada y Cancelada con motivo.

### Migraciones de esta rama
- `009_observaciones_cierre.sql` (columna `solicitudes_servicio.observaciones_cierre`). Bases viejas: corre antes `005`–`008` de las ramas anteriores.

## Estado por crítica

| # | Estado | Qué se hizo |
|---|---|---|
| #01 | Hecho | "Solicitudes recibidas" muestra "Cliente: …" en la lista y, en el detalle, nombre y teléfono (este solo tras aceptar). Backend: Solicitudes recibidas y agenda traen `clienteNombre` siempre y `clienteTelefono` cuando la cita está `Aceptada` o `Completada`. |
| #02 | Hecho | "Mis Solicitudes" muestra "con {especialista}" en la lista y, en el detalle, nombre, título y teléfono (este solo con cita aceptada). Backend: "Mis solicitudes" trae `proveedorNombre` y `proveedorTitulo`; `proveedorTelefono` solo cuando la cita está `Aceptada` o `Completada`. |
| #93 | Hecho | Se quitó el filtro muerto "Contrapropuesta"; tras cancelar se recarga la lista (respeta el filtro activo); el botón "Aceptar horario propuesto" se desactiva si la propuesta expiró; el detalle muestra información complementaria, observaciones, fecha de completada y nota de cierre. |
| #03 | Hecho | Cada cita de la Agenda muestra cliente y teléfono, 🏢 información complementaria (torre/apto), 📝 observaciones del cliente y "Cobrar $…". Backend: La agenda incluye `informacionComplementaria` (torre/apto), `observaciones` del cliente y `servicioPrecio`. |
| #35 | Ya estaba en `main` | La contrapropuesta ya muestra un calendario con las fechas y horarios libres del proveedor (`/fechas-disponibles-contrapropuesta` y `/slots-contrapropuesta`, permitidos al proveedor dueño), sin `datetime-local` a ciegas. |
| #92 | Hecho | Filtro por estado con conteos y paginación de 10 en 10 (en el navegador); **Actualizar** también refresca el detalle abierto; si falla abrir otra solicitud se limpia el detalle anterior. Los errores de las acciones ya salían junto a los botones. |
| #94 | Hecho | La Agenda arranca **desde hoy** (casilla "Incluir citas pasadas"); botones **Hoy** y **Limpiar**; valida `Desde > Hasta` y limpia la tabla si hay error; si la página queda vacía retrocede; botón **Cancelar** con motivo en citas que aún no empiezan; **Completar** solo aparece desde la hora de inicio. |
| #99 | Hecho | Colección Postman actualizada: registro con nombre/apellido/teléfono (y zonas para proveedor, con un `AUTH-00` que las consulta), perfiles con `nombres`/`apellidos`, servicios con descripción y duraciones válidas, nueva carpeta **3b Disponibilidad (HU-11)** y carpeta **8** con HU-12 a HU-19 (crear solicitud, cita propia cruzada, estado vacío, nombre del especialista, bandeja con cliente, contrapropuesta que bloquea el horario, aceptar, agenda, completar futura → 409, cancelar). **73 peticiones, 0 fallos (incluye ajustar la propuesta)** sobre una base nueva. |
| #101 | Parcial | Nuevo `database/seed.sql` (idempotente; contraseña `Demo1234` para todos) y nuevo `DisponibilidadControllerTests` (200 proveedor, 403 cliente, 401 sin token, 400 con mensaje). Las pruebas de Auth, PasswordReset y PerfilProveedor se agregaron en las ramas de Persona 1 y 2. **Falta:** Swagger/OpenAPI (requiere agregar `springdoc-openapi`, dependencia nueva que `AGENTS.md` pide acordar con el equipo) y pruebas de carga. |
| Plan de pruebas 019 E5 | Hecho | `GET /api/proveedor/solicitudes/agenda/{id}` y `?proveedorId=` con el id de otro proveedor responden **403** "No tienes permiso para consultar la agenda de otro proveedor" (antes 404 o la agenda propia). |
| #15 | Hecho | Una contrapropuesta `Sugerida` vigente reserva su horario: no aparece en los horarios libres, no se puede crear otra solicitud ni otra contrapropuesta encima (con el margen de 30 min). Si ya existían dos ofertas cruzadas (datos viejos), gana la primera que se acepte. |
| #16 | Hecho | Solo se puede marcar `Completada` a partir de la hora de inicio de la cita. |
| #17 | Hecho | Nueva columna `solicitudes_servicio.observaciones_cierre` (migración `009`): la nota del proveedor al completar va ahí y ya no pisa las `observaciones` del cliente. |
| #18 | Hecho | Cancelar usa bloqueo (`SELECT … FOR UPDATE`) y no permite cancelar una cita `Aceptada` que ya inició o pasó. |
| #19 | Ya estaba en `main` | El proveedor solo puede cancelar citas `Aceptada` (HU-17). Se quitaron los comentarios que quedaban en ese método. |
| #36 | Hecho | En "Solicitudes recibidas", una solicitud `Sugerida` muestra **"Ajustar el horario que propusiste"** con el mismo calendario de fechas y horarios libres; el cliente puede rechazar en cualquier momento. Backend: El proveedor puede **ajustar** su contrapropuesta mientras siga `Sugerida`. Una propuesta cuya hora ya pasó se considera expirada: no se puede aceptar (solo rechazar/cancelar) y deja de reservar el horario. |
| #37 | Hecho | Se retiró el campo muerto `observaciones` de `AceptarSolicitudDTO` (nunca se guardaba). |
| #38 | Hecho | `PATCH /rechazar` sobre una `Sugerida` hecha por el cliente aplica exactamente las mismas reglas que `/contrapropuesta/rechazar`: bloqueo y motivo opcional. |
| #39 | Hecho | `GET /api/solicitudes?estado=` (vacío) ya no da 400. |

## Decisiones tomadas
- **Filtros y paginación del proveedor (#92):** se hacen en el navegador; `GET /api/proveedor/solicitudes` sigue devolviendo la lista completa (la usa también el badge de pendientes).
- **Teléfonos (#01 #02):** solo se comparten con cita `Aceptada` o `Completada`, igual que en la ficha pública (#04).

## Verificación
- Backend: 270 pruebas OK, incluida la integración de P5 con las ideas de Samuel (nuevas: completar futura, cancelar pasada, rechazo unificado de `Sugerida`, controlador de disponibilidad).
- Frontend: `npm run check` y `npm run build` sin errores.
- Postman (`Tests/Api/AURA_API.postman_collection.json`) ejecutada completa sobre una base nueva con un ejecutor propio: **73/73 OK**.
- `seed.sql`: se ejecuta dos veces sin errores; los 4 usuarios entran con `Demo1234`; catálogo con 3 servicios y foto; agenda y "Mis Solicitudes" con los nombres de la contraparte.

## Pendientes y coordinación
1. **Push y PR:** nada se subió. Esta rama está encima de `persona5-solicitudes-slots`; el PR debe apuntar a esa rama.
2. **#101 Swagger/OpenAPI:** requiere la dependencia `springdoc-openapi-starter-webmvc-ui`. `AGENTS.md` prohíbe agregar dependencias sin acordarlo: si el equipo lo aprueba, basta añadirla al `pom.xml` y permitir `/swagger-ui/**` y `/v3/api-docs/**` en `SecurityConfig`.
3. **#101 pruebas de carga:** no se hicieron (existen pruebas de concurrencia en `RespuestaContrapropuestaIntegrationTests`).
4. **Bases existentes:** correr `009_observaciones_cierre.sql`.
5. **Ramas sin fusionar de otros:** `codex/hu15-proposal-schedule` y `fix/secure-request-transitions-dfdf840` tocan `SolicitudesRecibidasView` y `SecurityConfig`; revisar conflictos al fusionar.

## Plan de Pruebas v1.02: qué cambia en esta versión
Los 19 casos se pueden ejecutar sobre esta rama. Diferencias esperadas por las críticas del profesor (anotarlas en *Observaciones*):
- **Rutas:** el panel ahora usa `#/panel/disponibilidad`, `#/panel/agenda`, etc. Las rutas viejas del plan (`#/providers/availability`, `#/providers/agenda`) siguen mostrando "Acceso restringido" sin sesión (011 E5, 019 E6).
- **001 / 004:** el registro pide nombre, apellido y teléfono; la contraseña necesita mayúscula, minúscula y número (P1 #76).
- **003 E5:** el enlace de recuperación vence a los **5 minutos**. Requiere `.env` con las credenciales de correo.
- **006 / 007:** para dejar un servicio **Activo** el proveedor debe tener título, zona y horario (P3 #11).
- **011:** las horas van en bloques de 30 min. **E6:** la franja contigua 12:00–16:00 se guarda bien pero se **fusiona** con 08:00–12:00 en una sola fila 08:00–16:00 (P4 #23). **E3:** el día bloqueado aparece tachado en el calendario del cliente (P5 #90), y no se puede crear el periodo si hay solicitudes pendientes o aceptadas en esas fechas (P4 #25).
- **012:** 60 min de antelación, máximo 90 días, máximo 3 solicitudes abiertas, sin citas propias cruzadas; dirección de 5+ caracteres y barrio de 3+, con letras.
- **015 E10:** proponer otro horario sobre una solicitud **Sugerida** ahora **sí** se permite (el proveedor ajusta su propuesta, crítica #36). Aceptar o rechazar una Sugerida como proveedor sigue bloqueado.
- **015 E11 / 016 E9 (concurrencia):** cubiertas por `RespuestaContrapropuestaIntegrationTests`; a mano se puede usar Postman Runner con dos peticiones.
- **015 E12 / 016 E10 (error a mitad):** detener MySQL justo antes de pulsar *Aceptar*: la operación falla y la solicitud conserva su estado (todo ocurre en una transacción).
- **018 E1:** se puede completar desde la **hora de inicio** (#16). Usar la Aceptada de ayer del `seed.sql` (en Agenda marcar "Incluir citas pasadas").
- **019 E1:** la Agenda arranca desde hoy; las citas pasadas se ven con "Incluir citas pasadas".

## Pasos de prueba en el navegador

### 0. Antes de empezar
Prepara la base limpia, ejecuta también `database/seed.sql` y arranca como dice **"Cómo preparar y correr esta rama"**. Usuarios (contraseña `Demo1234`): proveedores `laura.gomez@demo.com`, `carlos.ruiz@demo.com`; clientes `ana.torres@demo.com`, `juan.perez@demo.com`.

### 1. Mis Solicitudes del cliente (#02 #39 #93)
1. Entra como **Ana** → **Mis Solicitudes**. ✅ Cada solicitud dice "con Laura Gómez" / "con Carlos Ruiz"; el filtro de estado ya no tiene "Contrapropuesta".
2. Abre la solicitud **Pendiente**. ✅ Muestra especialista y "Teléfono: se muestra cuando la cita esté aceptada", la información complementaria ("Torre 2, apto 301") y tus observaciones.
3. Abre la **Completada**. ✅ Muestra la fecha de completada y la "Nota de cierre del proveedor".
4. Filtra por **Pendiente**, abre esa solicitud y **cancélala** con un motivo. ✅ Desaparece de la lista filtrada.

### 2. Bandeja del proveedor (#01 #92 #35 #36)
1. Entra como **Laura** → **Solicitudes** (verás un número en la pestaña si hay pendientes). Crea antes una solicitud nueva como Ana o Juan si no hay.
2. ✅ Cada solicitud dice "Cliente: …". Usa el filtro **Estado** (muestra conteos) y, si hay más de 10, **Siguiente →**.
3. Abre una **Pendiente**: ✅ "Teléfono del cliente: se muestra cuando aceptes la solicitud". En **Proponer otro horario** elige un día del calendario y un bloque → **Enviar propuesta**.
4. Vuelve a abrirla (ahora **Sugerida**): ✅ aparece "Ajustar el horario que propusiste"; elige otro bloque y envía. ✅ Se actualiza la propuesta.
5. Pulsa **Actualizar** con el detalle abierto: ✅ el panel derecho también se refresca.

### 3. Respuesta del cliente (#15 #16 #36 #38)
1. Como el cliente de esa solicitud, en **Solicitar Servicio** elige a Laura, el mismo servicio y el día propuesto. ✅ La hora propuesta no aparece libre para nadie más.
2. En **Mis Solicitudes** acepta el horario propuesto. ✅ Queda **Aceptada** y ahora ves el teléfono de Laura.

### 4. Agenda (#03 #94 #16 #18)
1. Como Laura → **Agenda**. ✅ Arranca desde hoy; cada cita muestra 👤 cliente y 📞 teléfono, 🏢 torre/apto, 📝 observaciones y "Cobrar $…".
2. Marca **Incluir citas pasadas**, usa **Hoy** y **Limpiar**. Pon "Desde" mayor que "Hasta" → **Filtrar**: ✅ mensaje de error y la tabla se limpia.
3. En una cita futura: ✅ no aparece **Completar** ("disponible desde la hora de inicio"); sí aparece **Cancelar** → escribe un motivo → **Confirmar cancelación**.

### 5. Postman (#99)
1. Importa `Tests/Api/AURA_API.postman_collection.json` en Postman, sobre una base **limpia** (solo `schema.sql`, sin `seed.sql`).
2. **Run collection** en orden. ✅ Todas las peticiones en verde.
