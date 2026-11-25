# STATUS — Persona 1 (Auth, Sesión, Recuperación y Seguridad)

Rama: `persona1-auth-sesion` (creada sobre `persona2-bd-perfiles-excepciones`, PR #68). **Commits solo locales, sin push.**
Críticas: `#05 #60 #61 #62 #63 #64 #65 #71 #73 #74 #75 #76 #77 #78 #79 #80 #81 #96`.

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

## Pendientes
(se actualiza al avanzar)

## Pasos de prueba en el navegador
(se completa al terminar el frontend)
