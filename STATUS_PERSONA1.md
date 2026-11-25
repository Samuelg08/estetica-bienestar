# STATUS — Persona 1 (Auth, Sesión, Recuperación y Seguridad)

Rama: `persona1-auth-sesion` (creada sobre `persona2-bd-perfiles-excepciones`, PR #68). **Commits solo locales, sin push.**
Críticas: `#05 #60 #61 #62 #63 #64 #65 #71 #73 #74 #75 #76 #77 #78 #79 #80 #81 #96`.

## Estado por crítica

| # | Estado | Qué se hizo |
|---|---|---|
| #05 | Backend listo | Teléfono obligatorio también para clientes en el registro (DTO y servicio). |
| #64 | Backend listo | Patrón único de teléfono: 7–15 dígitos reales, admite `+`, espacios, paréntesis y guiones, máx. 20 caracteres. Igual en registro, perfil cliente y perfil proveedor. |
| #65 | Backend listo | Nombres y apellidos deben empezar con letra y solo admiten letras, espacios, `.`, `'` y `-`. Título, dirección y barrio deben contener letras. El truncado silencioso de `setZonaAtencion` ya se eliminó en PR #68. |
| #71 | Hecho en PR #68 | `HttpMessageNotReadableException` responde un mensaje genérico de formato inválido. |
| #76 | Backend listo | `PasswordPolicy`: mayúscula, minúscula y número, sin espacios. |
| #74 | Hecho | `GET /api/providers`, `/api/providers/{id}`, `/api/services` y `/api/catalog/**` ahora son solo para `CLIENTE` (antes también `PROVEEDOR`). Test nuevo: proveedor recibe 403. |
| #77 | Backend listo | Correo con dominio y punto (`prueba@localhost` se rechaza) en registro, login y recuperación. |

## Decisiones tomadas
- **Contraseña (#76):** además de prohibir espacios, se exige mayúscula + minúscula + número para que `1234567a` deje de ser válida. Las cuentas existentes siguen entrando: la política solo se aplica al crear o cambiar contraseña.
- **Nombres en registro:** el máximo pasa de 30 a 50 caracteres para igualar la columna `usuarios.nombres/apellidos (50)` y el perfil.
- **Dirección en registro:** máximo 100 (antes 60), igual que perfil y solicitud.

- **Zonas públicas (#74):** `GET /api/providers/profile/zones` sigue sin login porque el formulario de registro de proveedor necesita listar las zonas antes de tener cuenta.

## Pendientes
(se actualiza al avanzar)

## Pasos de prueba en el navegador
(se completa al terminar el frontend)
