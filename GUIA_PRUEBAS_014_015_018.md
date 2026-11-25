# Guía de ejecución — Casos de prueba 014, 015 y 018 (rama `version-pruebas`)

## 0. Preparación (una vez antes de empezar, y otra si quieres repetir desde cero)

1. **Base de datos** (borra todo y carga datos listos para estas pruebas):
   - Linux: `./reiniciar-bd.sh` desde la carpeta del proyecto.
   - Windows (CMD, en la carpeta del proyecto):
     ```
     mysql -u root -p -e "DROP DATABASE IF EXISTS bienestar_en_casa; CREATE DATABASE bienestar_en_casa CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
     mysql -u root -p bienestar_en_casa < database\schema.sql
     mysql -u root -p bienestar_en_casa < database\seed.sql
     mysql -u root -p bienestar_en_casa < database\datos_prueba_014_015.sql
     ```
   - MySQL Workbench: ejecuta el `DROP/CREATE` de arriba y luego abre y ejecuta (⚡) `schema.sql`, `seed.sql` y `datos_prueba_014_015.sql`, en ese orden.
2. **Backend:** `./iniciar-backend.sh` (o `cd backend` y `mvnw spring-boot:run`). Espera "Started BackendApplication".
3. **Frontend:** en otra terminal `./iniciar-frontend.sh` (o `cd frontend` y `npm run dev`). Abre http://localhost:5173

**Cuentas** (contraseña `Demo1234` en todas):

| Cuenta | Rol |
|---|---|
| `laura.gomez@demo.com` | Proveedor A (recibe casi todas las solicitudes) |
| `carlos.ruiz@demo.com` | Proveedor B |
| `ana.torres@demo.com`, `juan.perez@demo.com` | Clientes |

Cada solicitud de prueba tiene en **Observaciones** el escenario al que pertenece (por ejemplo "Prueba 015 E1: aceptar"). Las fechas son relativas al día en que cargaste la base (+3, +4… días).

**Peticiones a la API (Postman):** primero `POST http://localhost:8080/api/auth/login` con `{"correo":"laura.gomez@demo.com","contrasena":"Demo1234"}`; copia `accessToken` y úsalo en *Authorization → Bearer Token*. Para las peticiones `PATCH` usa *Body → raw → JSON*.

Ids útiles:

| Id | Qué es |
|---|---|
| `00000000-0000-4000-8500-000000000006` | Solicitud **de Carlos** (para 014 E5) |
| `00000000-0000-4000-8600-000000000006` | "Prueba 015 E6 y E7" |
| `00000000-0000-4000-8600-000000000007` | "Prueba 015 E8, E9 y E12" |
| `00000000-0000-4000-8600-000000000008` / `…009` | "Prueba 015 E11" (A y B) |
| `00000000-0000-4000-8500-000000000004` | Cita **Aceptada de ayer** de Juan con Laura (018 E1 y E3) |
| `00000000-0000-4000-8500-000000000001` | Pendiente (018 E2) |
| `00000000-0000-4000-8600-000000000010` | "Prueba 018 E2: solicitud Sugerida" |
| `00000000-0000-4000-8500-000000000005` / `…8600-000000000001` | Rechazada / Cancelada (018 E2) |

---

## Caso 014 — Consulta de solicitudes recibidas por el Proveedor

| Esc. | Pasos | Resultado esperado | Resultado preliminar |
|---|---|---|---|
| E1 | Entra como **Laura** → pestaña **Solicitudes**. Revisa la lista y usa el filtro **Estado**. | Solo solicitudes de Laura, con su estado (Pendiente, Aceptada, Rechazada, Cancelada). No aparecen las de Carlos ("Limpieza facial profunda"). | ✅ C — 13 solicitudes, todas de Laura |
| E2 | Abre la Pendiente con observación "Tengo una mascota en casa". | Muestra dirección, barrio, información complementaria ("Torre 2, apto 301") y observaciones. | ✅ C |
| E3 | Pestaña **Mis Servicios** → **Editar** en "Masaje relajante" → nombre "Masaje relajante premium", precio 95000, duración 90 → **Guardar Cambios**. Vuelve a **Solicitudes** y abre la misma solicitud de E2. | La solicitud sigue mostrando "Masaje relajante", $85.000 y 60 min (precio y duración **conservados**). | ✅ C |
| E4 | Filtra **Rechazada** y abre "Masaje con piedras calientes"; filtra **Cancelada** y abre "Prueba 014 E4". | Estado, fecha de creación, última actualización y el motivo ("Ese día estaré fuera de la ciudad" / "Tengo un compromiso familiar ese día"). | ✅ C |
| E5 | Postman con el token de **Laura**: `GET http://localhost:8080/api/proveedor/solicitudes/00000000-0000-4000-8500-000000000006` | **403** "No tienes permiso para consultar esta solicitud", sin datos. | ✅ C |
| E6 | Cierra sesión y abre http://localhost:5173/#/panel/solicitudes. En Postman, `GET http://localhost:8080/api/proveedor/solicitudes` **sin** token. | Navegador: "Acceso restringido: Debes iniciar sesión como proveedor…". API: **401** "Debes iniciar sesión para acceder a este recurso". | ✅ C |

---

## Caso 015 — Respuesta del Proveedor a una solicitud

Todo como **Laura**, pestaña **Solicitudes**, salvo donde se indique.

| Esc. | Pasos | Resultado esperado | Resultado preliminar |
|---|---|---|---|
| E1 | Abre "Prueba 015 E1: aceptar" → **Aceptar horario solicitado**. | Pasa a **Aceptada**, con inicio/fin según la duración conservada (60 min) y "Última actualización" nueva. | ✅ C |
| E2 | Abre "Prueba 015 E2…" → **Aceptar horario solicitado**. (Ese día Laura tiene un periodo no disponible cargado desde la base: la app ya no deja crearlo encima de una solicitud, ver Observación 1.) | Error "El horario solicitado no se encuentra disponible. El proveedor tiene un periodo no disponible registrado." y sigue **Pendiente**. | ✅ C (con observación) |
| E3 | Abre "Prueba 015 E3…" (se cruza con la Aceptada de Juan) → **Aceptar horario solicitado**. | Error "El horario presenta un conflicto con otra reserva aceptada o con su margen de transición" y sigue **Pendiente**. | ✅ C |
| E5 | Abre "Prueba 015 E4 y E5: rechazar" sin escribir motivo. (En Postman: `PATCH …/api/solicitudes/00000000-0000-4000-8600-000000000005/rechazar` con `{"motivoRechazo":""}`.) | Navegador: **Rechazar solicitud** deshabilitado y "El motivo de rechazo es obligatorio.". API: **400** con ese mensaje. Sigue **Pendiente**. | ✅ C |
| E4 | En la misma solicitud escribe un motivo → **Rechazar solicitud**. | Pasa a **Rechazada**, guarda el motivo y actualiza la fecha. | ✅ C |
| E7 | Postman: `PATCH …/api/solicitudes/00000000-0000-4000-8600-000000000006/contrapropuesta` con `{"nuevaFechaHora":"AAAA-MM-DDT22:00:00","nota":"fuera de horario"}` (usa la fecha de esa solicitud). En el navegador no se puede elegir una hora fuera de horario: solo se listan bloques libres. | **400** "El horario solicitado no se encuentra disponible…" y sigue **Pendiente**. | ✅ C |
| E6 | Abre "Prueba 015 E6 y E7" → **Proponer otro horario** → elige un día y un bloque → **Enviar propuesta**. | Pasa a **Sugerida** con la fecha/hora propuesta y la fecha actualizada. | ✅ C |
| E8 | Postman con el token de **Carlos**, sobre `…8600-000000000007`: `PATCH …/aceptar` (`{}`), `PATCH …/rechazar` (`{"motivoRechazo":"x motivo"}`), `PATCH …/contrapropuesta` (`{"nuevaFechaHora":"AAAA-MM-DDT15:00:00"}`). | Las tres **403** y la solicitud sigue **Pendiente**. | ✅ C |
| E9 | Las mismas tres peticiones **sin** token. | Las tres **401**; sigue **Pendiente**. | ✅ C |
| E10 | Navegador: en Aceptada, Rechazada y Cancelada no aparecen los botones de responder. Postman con **Laura**: `aceptar`, `rechazar`, `contrapropuesta` sobre una Aceptada (`…8500-000000000002`), una Rechazada (`…8500-000000000005`), una Cancelada (`…8600-000000000001`) y la Sugerida de E6 (`…8600-000000000006`). | Aceptada, Rechazada y Cancelada: **409** en las tres y el estado no cambia. Sugerida: aceptar y rechazar → **403**. | ⚠️ NC parcial: **proponer sobre la Sugerida responde 200** (ver Observación 2) |
| E11 | Envía **a la vez** la aceptación de "Prueba 015 E11 (A)" y "(B)" (ver comando abajo). | Una queda **Aceptada**; la otra sigue **Pendiente** con "El horario presenta un conflicto con otra reserva aceptada…". | ✅ C (5 de 5 intentos) |
| E12 | Crea el trigger de fallo (abajo) → acepta "Prueba 015 E8, E9 y E12" en el navegador → borra el trigger. | Error al aceptar; la solicitud sigue **Pendiente**, sin cambiar "Última actualización", y no aparece en la Agenda. | ✅ C |

**Comando para E11** (Linux; primero guarda el token de Laura en `TOKEN`):
```bash
for id in 00000000-0000-4000-8600-000000000008 00000000-0000-4000-8600-000000000009; do
  curl -s -X PATCH http://localhost:8080/api/solicitudes/$id/aceptar -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" -d '{}' & 
done; wait
```
En Windows (PowerShell 7 o superior):
```powershell
$h = @{ Authorization = "Bearer $env:TOKEN" }
"00000000-0000-4000-8600-000000000008","00000000-0000-4000-8600-000000000009" | ForEach-Object -Parallel { Invoke-RestMethod -Method Patch -Uri "http://localhost:8080/api/solicitudes/$_/aceptar" -Headers $using:h -ContentType "application/json" -Body "{}" }
```

**Trigger para E12** (MySQL Workbench o consola; simula un fallo de la base justo al confirmar):
```sql
USE bienestar_en_casa;
DELIMITER //
CREATE TRIGGER fallo_simulado_e12 BEFORE UPDATE ON solicitudes_servicio
FOR EACH ROW
BEGIN
    IF NEW.estado = 'Aceptada' AND OLD.id = '00000000-0000-4000-8600-000000000007' THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Fallo simulado para la prueba E12';
    END IF;
END //
DELIMITER ;
```
Al terminar: `DROP TRIGGER fallo_simulado_e12;`

---

## Caso 018 — Finalización del servicio

Regla del equipo: una reserva se puede marcar «Completada» **a partir de su hora de inicio** (crítica #16). Ejecuta **E3 antes de E1**, porque ambos usan la cita de ayer.

| Esc. | Pasos | Resultado esperado | Resultado preliminar |
|---|---|---|---|
| E3 | Postman con el token de **Carlos**: `PATCH http://localhost:8080/api/solicitudes/00000000-0000-4000-8500-000000000004/completar` con `{"observaciones":"intento ajeno"}`. | **403** "Solo el proveedor asignado puede marcar esta reserva como completada"; sigue **Aceptada**. | ✅ C |
| E1 | Entra como **Laura** → pestaña **Agenda** → marca **Incluir citas pasadas** → en la cita de ayer (Juan Pérez, Masaje relajante) pulsa **Completar** → escribe una nota (opcional) → **Confirmar finalización**. | Pasa a **Completada**, se actualiza la fecha de última actualización y se ve el nuevo estado al consultarla. | ✅ C |
| E2 | En el navegador, las solicitudes Pendiente, Sugerida, Rechazada y Cancelada no muestran **Completar**. En Postman con **Laura**: `PATCH …/api/solicitudes/{id}/completar` con `{}` para `…8500-000000000001` (Pendiente), `…8600-000000000010` (Sugerida), `…8500-000000000005` (Rechazada) y `…8600-000000000001` (Cancelada). | Las cuatro **409** "Solo se pueden marcar como completadas reservas en estado 'Aceptada'. Estado actual: …"; ninguna cambia de estado. | ✅ C |
| E4 | Laura → **Solicitudes** → filtro **Completada** → abre la cita de E1. Como **Juan** → **Mis Solicitudes** → abre la misma cita. | Estado **Completada**, fecha de creación y fecha de última actualización (además de la fecha de finalización y la nota de cierre). | ✅ C |
| E5 | En el mismo detalle de E4, revisa qué información se muestra. | Estado actual y fechas principales, **sin** historial de cambios de estado. | ✅ C |

Extra (no está en el plan, sirve como evidencia de la regla): intentar completar la Aceptada **futura** (`…8500-000000000002`) responde **409** "Solo puedes marcar la cita como completada a partir de su hora de inicio (…)".

### Observaciones para el registro
1. **015 E2:** desde la crítica #25 la aplicación no permite registrar un periodo no disponible encima de solicitudes Pendientes, Sugeridas o Aceptadas; por eso el periodo se carga directamente en la base. La revalidación al aceptar funciona.
2. **015 E10 (Sugerida → proponer):** desde la crítica #36 del profesor el proveedor **puede ajustar** su propuesta mientras el cliente no responde, así que esa parte del escenario cambia por diseño. Aceptar o rechazar una Sugerida como proveedor sigue bloqueado (403). Sugerencia: actualizar el resultado esperado del plan o anotarlo como cambio aprobado.
3. **015 E11 en MariaDB:** antes de este ajuste, en MariaDB 11.8 la segunda aceptación simultánea respondía 500 (el estado final sí era correcto). Se corrigió fijando el aislamiento de transacciones en *read committed* (`application.properties`); en MySQL 8 el comportamiento es el mismo.
