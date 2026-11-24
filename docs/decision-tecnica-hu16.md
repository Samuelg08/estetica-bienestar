# Decisión técnica de concurrencia y atomicidad para HU-016

## Contexto

Cuando dos clientes responden de forma simultánea aceptando contrapropuestas en estado `Sugerida` dirigidas al mismo proveedor cuyos horarios sugeridos se superponen (o invaden el margen de transición de 30 minutos), una verificación aislada por fila de solicitud no evitaría que ambas terminen confirmadas en estado `Aceptada`. Además, cualquier fallo durante el proceso de confirmación debe revertir íntegramente la operación para no dejar estados parciales ni reservas inconsistentes.

## Decisión

La aceptación y el rechazo de contrapropuestas (`aceptarContrapropuesta` y `rechazarContrapropuesta`) se ejecutan dentro de transacciones ACID gestionadas por Spring (`@Transactional`):

1. **Bloqueo pesimista sobre la solicitud (`findByIdForUpdate`):** utiliza `LockModeType.PESSIMISTIC_WRITE` (`SELECT ... FOR UPDATE`) sobre la fila en `SOLICITUDES_SERVICIO` antes de validar propiedad y estado `Sugerida`, serializando intentos concurrentes sobre la misma solicitud.
2. **Bloqueo pesimista sobre la fila del proveedor (`usuarioRepository.findByIdForUpdate`):** al aceptar una contrapropuesta, la transacción adquiere `LockModeType.PESSIMISTIC_WRITE` sobre la fila del proveedor en `usuarios`. Esto serializa las confirmaciones de un mismo proveedor sin bloquear a otros proveedores del sistema.
3. **Lectura bloqueante para detección de solapamientos:** dentro de la sección crítica protegida por el bloqueo del proveedor, la consulta `findByProveedorIdAndEstadoInAndIdNotAndFechaHoraInicioLessThanAndFechaHoraFinGreaterThan` también usa `@Lock(LockModeType.PESSIMISTIC_WRITE)`. En MySQL/InnoDB bajo el nivel de aislamiento por defecto `REPEATABLE READ`, una lectura con `FOR UPDATE` ejecuta *current read* y observa inmediatamente cualquier reserva `Aceptada` confirmada por una transacción previa recién finalizada, evitando lecturas obsoletas de *snapshot*.
4. **Bloqueo optimista adicional (`@Version`):** la entidad `SolicitudServicio` mantiene la columna `version` (`@Version`) como segunda línea de defensa para detectar escrituras concurrentes fuera de flujo.
5. **Atomicidad:** si falla la validación de disponibilidad, existe conflicto con otra reserva aceptada o ocurre cualquier excepción en tiempo de ejecución antes del *commit*, Spring revierte automáticamente la transacción completa y la solicitud permanece en estado `Sugerida`.

## Consecuencias

- Como máximo una de las contrapropuestas superpuestas del mismo proveedor puede pasar a estado `Aceptada`; las restantes permanecen en `Sugerida` e informan el conflicto con la reserva confirmada.
- Proveedores distintos continúan procesando aceptaciones en paralelo sin contención mutua.
- Esta estrategia depende de bloqueos por fila en motores transaccionales (MySQL 8.0 InnoDB en producción y H2 en pruebas) y debe revisarse si cambia el motor de persistencia.
