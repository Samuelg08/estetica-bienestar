# Decisión de dominio para HU-018 (Finalización del servicio)

## Contexto

La especificación de la HU-018 establece como condición previa definir si el sistema confiará en la confirmación del Proveedor al marcar una reserva `Aceptada` como `Completada`, o si restringirá la operación hasta después de la hora calculada de finalización (`fechaHoraFin`).

## Decisión

1. **Confianza en la confirmación del Proveedor:** El backend permite al proveedor asignado marcar como `Completada` cualquier reserva propia que se encuentre en estado `Aceptada`, sin exigir que el reloj del servidor supere `fechaHoraFin`.
   - La duración registrada en el catálogo de servicios es estimada (HU-006), por lo que una atención a domicilio puede finalizar antes del tiempo calculado inicialmente.
   - Evita bloquear operativamente al proveedor cuando concluye el servicio anticipadamente y permite ejecutar pruebas funcionales de punta a punta sobre reservas recién confirmadas.
2. **Confirmación visual obligatoria en el frontend:** Para prevenir cierres accidentales antes de prestar el servicio, tanto en la vista de solicitudes recibidas como en la agenda del proveedor la acción **"Marcar como completada"** abre un diálogo modal de confirmación explícita con el resumen de la reserva antes de enviar `PATCH /api/solicitudes/{id}/completar`.
3. **Trazabilidad limitada (R-11):** Se actualiza `estado = "Completada"`, `fechaCompletada` y `fechaUltimaActualizacion` conservando `fechaCreacion`, sin mantener un historial detallado de transiciones de estado.
4. **Control de concurrencia y acceso:** El endpoint queda restringido a `ROLE_PROVEEDOR` en `SecurityConfig`, valida la titularidad del proveedor asignado (`AccesoDenegadoException`) y adquiere bloqueo pesimista (`findByIdForUpdate`) dentro de `@Transactional`.
