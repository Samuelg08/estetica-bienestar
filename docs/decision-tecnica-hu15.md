# Decisión técnica de concurrencia para HU-15

## Contexto

Dos solicitudes pendientes del mismo proveedor pueden proponer periodos que se cruzan. Si ambas se aceptaran simultáneamente, una verificación de disponibilidad aislada por solicitud no impediría que las dos terminaran confirmadas.

## Decisión

La aceptación se ejecuta en una transacción. Primero bloquea la solicitud que se procesa y luego bloquea la fila del proveedor con `PESSIMISTIC_WRITE`. Todas las aceptaciones del mismo proveedor quedan serializadas, mientras que proveedores distintos pueden procesarse en paralelo. Dentro del bloqueo, el servicio recalcula la hora de finalización con la duración guardada, valida la franja de disponibilidad y busca reservas aceptadas que se crucen o invadan el margen de transición. Solo después guarda el nuevo estado.

La entidad de solicitud conserva además su versión optimista para detectar actualizaciones concurrentes sobre la misma solicitud. El bloqueo por proveedor resuelve el conflicto entre solicitudes diferentes, que una versión por solicitud no detecta.

## Consecuencias

- Si una aceptación falla, la transacción revierte los cambios y la solicitud conserva su estado previo.
- Para un mismo proveedor, las aceptaciones se procesan una a la vez; los demás proveedores no quedan bloqueados.
- La decisión usa bloqueos de filas de MySQL/InnoDB y debe revisarse si cambia el motor de base de datos.
