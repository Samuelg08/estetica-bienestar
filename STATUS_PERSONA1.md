# STATUS — Persona 1 (Auth, Sesión, Recuperación y Seguridad)

Rama: `persona1-auth-sesion` (creada sobre `persona2-bd-perfiles-excepciones`, PR #68). **Commits solo locales, sin push.**
Críticas: `#05 #60 #61 #62 #63 #64 #65 #71 #73 #74 #75 #76 #77 #78 #79 #80 #81 #96`.

## Cómo preparar y correr esta rama

### 1. Traer la rama
```
git fetch origin
git checkout persona1-auth-sesion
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
- `database/migrations/006_reset_nonce_usuarios.sql` (columna `usuarios.reset_nonce`). Si tu base viene de antes del PR #68, corre también `005_tercera_forma_normal.sql` primero.

## Estado por crítica

| # | Estado | Qué se hizo |
|---|---|---|
| #05 | Hecho | Teléfono obligatorio también para clientes en el registro (DTO, servicio y formulario: el campo Teléfono ahora aparece para ambos roles). |
| #60 | Hecho | Sección **Cambiar contraseña** al final de *Mi Perfil* (cliente y proveedor): contraseña actual, nueva y confirmación, con botón Mostrar/Ocultar. La sesión actual sigue abierta con el token nuevo. Backend: nuevo `PATCH /api/auth/password` con `contrasenaActual` y `nuevaContrasena`. Verifica la clave actual, aplica la política, cierra las demás sesiones (sube `versionSesion`) y devuelve un token nuevo para seguir en la sesión actual. Errores por campo con 400. |
| #61 | Hecho | Si el correo no se puede enviar (SMTP sin credenciales o caído), el backend registra el error en el log y responde 200 igual que con un correo inexistente: ya no hay 500 ni se revela qué correos existen. `EmailService` usa logger en vez de `System.out`. |
| #62 | Hecho | Nueva columna `usuarios.reset_nonce`. Cada solicitud genera un nonce nuevo que va dentro del token; al restablecer se compara y luego se borra. Pedir un segundo enlace invalida el primero. Migración `006_reset_nonce_usuarios.sql`. |
| #63 | Hecho | Al restablecer la contraseña, `RestablecerPassword` avisa a `App.svelte`, que borra el token de `sessionStorage` y la sesión en memoria; el botón final dice **Ir a iniciar sesión** y el login muestra "Tu contraseña cambió…". |
| #64 | Hecho | Patrón único de teléfono: 7–15 dígitos reales, admite `+`, espacios, paréntesis y guiones, máx. 20 caracteres. Igual en registro, perfil cliente y perfil proveedor, y el frontend usa las mismas reglas (`frontend/src/lib/validacion.ts`). |
| #65 | Hecho | Nombres y apellidos deben empezar con letra y solo admiten letras, espacios, `.`, `'` y `-`. Título, dirección y barrio deben contener letras. El truncado silencioso de `setZonaAtencion` ya se eliminó en PR #68. |
| #71 | Hecho en PR #68 | `HttpMessageNotReadableException` responde un mensaje genérico de formato inválido. |
| #75 | Hecho | Si `POST /api/auth/logout` falla (servidor caído o error), la sesión local **no** se borra y se muestra "No pudimos cerrar tu sesión en el servidor…" para reintentar; si responde 401 (token ya inválido) se considera cerrada. El mensaje de error se limpia al pasar entre Iniciar sesión y Registrarse. |
| #76 | Hecho | `PasswordPolicy`: mayúscula, minúscula y número, sin espacios (backend y frontend). Nuevo componente `InputContrasena` con botón **Mostrar / Ocultar** en Login, Registro y Restablecer. |
| #73 | Hecho | Nuevo `frontend/src/lib/http.ts` con `fetchConAuth`: si una petición con token recibe 401, avisa a `App.svelte`, que borra la sesión y lleva al login con el mensaje "Tu sesión expiró…". Lo usan todos los servicios autenticados (34 llamadas en 8 archivos). |
| #74 | Hecho | `GET /api/providers`, `/api/providers/{id}`, `/api/services` y `/api/catalog/**` ahora son solo para `CLIENTE` (antes también `PROVEEDOR`). Test nuevo: proveedor recibe 403. |
| #78 | Hecho | Registro: al cambiar el rol se limpian errores y mensajes; al escribir en un campo se borra su error; los campos con error se marcan con borde magenta `#FF5597`; tras registrarse aparece el botón **Ir a iniciar sesión**. |
| #79 | Hecho | El desplegable de zonas se cierra al salir del campo (clic o Tab fuera), en Registro y en Perfil del proveedor. |
| #80 | Hecho | Perfil cliente: cada campo inválido se marca en rojo con su mensaje debajo (HU-004 CA-4). Login: contraseña con solo espacios se rechaza y máx. 70 caracteres (correo máx. 50). Restablecer: lee el token también cuando cambia el enlace (`hashchange`) y detecta antes de enviar si el enlace ya expiró. |
| #81 | Hecho | El saludo muestra "Hola, {nombre}" (si no hay nombre, el correo). Login y `/api/auth/me` devuelven `nombre` y `apellido`. `JwtConfig` rechaza tokens sin `sub`. Eliminados `IUsuarioRepository` y `Rol.java` (sin uso) y el `PUT /api/providers/profile/{id}` duplicado (el frontend usa `PUT /api/providers/profile`). |
| #77 | Hecho | Correo con dominio y punto (`prueba@localhost` se rechaza) en registro, login y recuperación, con la misma regla en el frontend. "Recuperar contraseña" valida el formato y bloquea el reenvío durante 60 segundos. |
| #96 | Hecho | Cada pestaña tiene su ruta: proveedor `#/panel/perfil`, `#/panel/servicios`, `#/panel/disponibilidad`, `#/panel/solicitudes`, `#/panel/agenda`; cliente `#/cliente/perfil`, `#/cliente/solicitar`, `#/cliente/solicitudes` (el catálogo sigue en `#/catalog…`). F5 mantiene la vista. Sin sesión, estas rutas muestran un aviso de acceso restringido propio para proveedor o cliente (ya no el del catálogo). |

## Decisiones tomadas
- **Contraseña (#76):** además de prohibir espacios, se exige mayúscula + minúscula + número para que `1234567a` deje de ser válida. Las cuentas existentes siguen entrando: la política solo se aplica al crear o cambiar contraseña.
- **Nombres en registro:** el máximo pasa de 30 a 50 caracteres para igualar la columna `usuarios.nombres/apellidos (50)` y el perfil.
- **Dirección en registro:** máximo 100 (antes 60), igual que perfil y solicitud.
- **Zonas públicas (#74):** `GET /api/providers/profile/zones` sigue sin login porque el formulario de registro de proveedor necesita listar las zonas antes de tener cuenta.

- **SMTP (#61):** no se agregó Mailtrap ni perfil `dev` (serían dependencias/configuración nueva). Se usan las credenciales reales en `.env`; el backend debe arrancarse cargando ese archivo (`set -a; source ../.env; set +a; ./mvnw spring-boot:run`).
- **Commits combinados:** cuando dos críticas cambian las mismas líneas o el mismo archivo se hizo un solo commit con ambos números (#61/#62, #78/#79, #63/#80 en `RestablecerPassword`).
- **Bases existentes (#62):** ejecutar `database/migrations/006_reset_nonce_usuarios.sql` (Hibernate también la crea sola con `ddl-auto=update`).

- **Cambio de contraseña (#60):** al cambiarla se invalidan las otras sesiones abiertas (otros navegadores), pero la actual continúa con el token nuevo que devuelve el endpoint.

- **Logout fallido (#75):** se prefirió mantener la sesión abierta para no dejar un JWT vivo en el servidor mientras el usuario cree que salió (HU-002 CA-7).

- **Rutas (#96):** el panel del proveedor usa el prefijo `/panel/` para no confundirse con las rutas públicas del catálogo (`/providers/...`).

## Verificación
- Backend: 248 pruebas OK (`./mvnw test`), con pruebas nuevas para validaciones, catálogo 403, recuperación (#61/#62) y cambio de contraseña (#60).
- Frontend: `npm run check` y `npm run build` sin errores.
- API en vivo sobre una base nueva: 12 escenarios OK (registro sin teléfono → 400, nombre `12345` → 400, proveedor en catálogo → 403, cambio de contraseña, token viejo → 401, recuperación sin SMTP → 200, `prueba@localhost` → 400, logout).

## Pendientes y coordinación
1. **Push y PR:** nada se subió. Esta rama está encima de `persona2-bd-perfiles-excepciones`; el PR debe apuntar a esa rama hasta que se fusione el PR #68 y luego a `main`.
2. **#05 en reservas (Persona 5):** clientes antiguos sin teléfono aún pueden reservar. Arreglo sugerido: en `SolicitudServicioServiceImpl.crearSolicitud`, rechazar con 400 si `usuario.getTelefono()` está vacío y pedir completarlo en *Mi Perfil*.
3. **Postman y `seed.sql` (Persona 6):** el registro de cliente ahora exige `telefono`, los nombres deben tener letras y las contraseñas necesitan mayúscula, minúscula y número. `EXP-09` (proveedor en catálogo → 403) ahora debería pasar.
4. **Catálogo solo para clientes (Persona 4):** cualquier vista de proveedor que llame `/api/catalog/**`, `/api/providers` o `/api/services` recibirá 403.
5. **`App.svelte` (Persona 5, #97):** se agregaron rutas `#/panel/...` y `#/cliente/...`; si Persona 5 toca la navegación debe partir de esta versión.
6. **Correo real:** para que llegue el correo de recuperación hay que arrancar el backend con el `.env` cargado (ver abajo).

## Pasos de prueba en el navegador

### 0. Antes de empezar
Prepara la base limpia y arranca backend y frontend como dice **"Cómo preparar y correr esta rama"** (arriba). Abre **http://localhost:5173**.

### 1. Registro: validaciones (#05 #64 #65 #76 #77 #78)
1. Clic en **Registrarse**, "Quiero registrarme como" = **Cliente**.
2. Llenar: Nombre `12345`, Apellido `@@@`, Correo `prueba@localhost`, Contraseña `1234567a`, Teléfono `ab`, Dirección principal `Calle 5`.
3. Clic en **Crear cuenta**. ✅ Cada campo malo muestra su mensaje y queda con **borde magenta** (nombre, apellido, correo, contraseña, teléfono).
4. Escribe en **Nombre** `Ana`. ✅ El error de ese campo desaparece al escribir.
5. Cambia el rol a **Proveedor** y vuelve a **Cliente**. ✅ Todos los errores se borran.
6. En **Contraseña** escribe algo y pulsa **Mostrar**. ✅ Se ve el texto; **Ocultar** lo vuelve a esconder.

### 2. Registro correcto y botón a login (#05 #78)
1. Cliente: Nombre `Ana`, Apellido `Prueba`, Correo `ana@test.com`, Contraseña `ClaveSegura1`, Teléfono `+57 300 123 4567`, Dirección `Calle 5 # 10-20`.
2. **Crear cuenta**. ✅ Mensaje "Cuenta creada" con botón **Ir a iniciar sesión**; al pulsarlo se abre el login.

### 3. Zonas en registro de proveedor (#79)
1. **Registrarse** → **Proveedor**. Clic en el buscador **Zona de atención** (se abre la lista).
2. Haz clic en **Descripción del perfil** o pulsa Tab. ✅ La lista de zonas se cierra sola.
3. Completa: Nombre `Luis`, Apellido `Prov`, Correo `luis@test.com`, Contraseña `ClaveSegura1`, Teléfono `3001112233`, una zona → **Crear cuenta**.

### 4. Login y saludo (#80 #81 #75)
1. En **Iniciar sesión** pon el correo `ana@test.com` y en contraseña solo espacios → **Iniciar sesión**. ✅ "Ingresa tu contraseña."
2. Con una contraseña incorrecta aparece el error rojo; luego pulsa **Registrarse** arriba. ✅ El error rojo ya no aparece en Registro.
3. Entra con `ana@test.com` / `ClaveSegura1`. ✅ Arriba dice **"Hola, Ana"** (no el correo).

### 5. F5 mantiene la pestaña (#96)
1. Como Ana, pulsa **Mis Solicitudes** (URL `#/cliente/solicitudes`) y presiona **F5**. ✅ Sigues en Mis Solicitudes.
2. Repite con **Mi Perfil** (`#/cliente/perfil`).
3. Como Luis: **Agenda**, **Disponibilidad**, **Solicitudes** → F5 en cada una. ✅ No vuelve a Mi Perfil.
4. Cierra sesión y abre `http://localhost:5173/#/panel/agenda`. ✅ Aviso "Debes iniciar sesión como proveedor…" (no el del catálogo).

### 6. Proveedor no ve el catálogo (#74)
1. Entra como Luis y abre `http://localhost:5173/#/catalog`. ✅ No carga el catálogo de clientes (el backend responde 403).

### 7. Perfil cliente con errores por campo (#80 #64 #65)
1. Como Ana → **Mi Perfil**. Pon Teléfono `-------` y Barrio `12345` → **Guardar perfil**.
2. ✅ Ambos campos en magenta, con su mensaje debajo, y "Revisa los campos marcados en rojo" junto al botón.

### 8. Cambiar contraseña con sesión iniciada (#60)
1. En **Mi Perfil** baja a **Cambiar contraseña**.
2. Contraseña actual `Equivocada1`, Nueva `ClaveNueva2`, Confirmar `ClaveNueva2` → **Actualizar contraseña**. ✅ "La contraseña actual no es correcta".
3. Contraseña actual `ClaveSegura1` → **Actualizar contraseña**. ✅ Mensaje verde y sigues dentro de la app.
4. Cierra sesión y entra con `ClaveNueva2`. ✅ Funciona; con `ClaveSegura1` ya no.
5. Repite en **Mi Perfil** de Luis (proveedor): la sección también está ahí.

### 9. Sesión vencida en cualquier vista (#73)
1. Abre la app en **dos pestañas** con la misma cuenta… o más simple: inicia sesión, abre las herramientas del navegador (F12) → *Application* → *Session Storage* → cambia el valor de `aura.accessToken` por `x`.
2. Pulsa **Mis Solicitudes** o guarda el perfil. ✅ Vuelve al login con "Tu sesión expiró o fue cerrada…".

### 10. Recuperar contraseña (#61 #62 #63 #77)
1. Cierra sesión → en Login pulsa **¿Olvidaste tu contraseña?**
2. Escribe `prueba@localhost` → **Enviar Enlace**. ✅ Error de formato.
3. Escribe `ana@test.com` → **Enviar Enlace**. ✅ Mensaje de éxito (aunque el correo no se pueda enviar, nunca sale error 500) y el botón muestra "Puedes reenviar en 60 s".
4. Con el backend arrancado con `.env`: pide el enlace, espera 60 s, pídelo otra vez. Abre el **primer** correo → pon una contraseña nueva → **Guardar**. ✅ "El enlace de recuperación es inválido o ha expirado". El **segundo** enlace sí funciona.
5. Tras restablecer, pulsa **Ir a iniciar sesión**. ✅ Llegas al login con "Tu contraseña cambió…" y la sesión anterior quedó cerrada.
6. Abre un enlace de recuperación de más de 5 minutos. ✅ Avisa "Este enlace de recuperación ya expiró" antes de enviar.
