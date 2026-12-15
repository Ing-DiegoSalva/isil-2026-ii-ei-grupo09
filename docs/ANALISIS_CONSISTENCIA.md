# Análisis de consistencia entre MySQL (Pedidos) y SQL Server (Inventario)

## Propiedad de los datos
| Dato | Propietario | Base |
|---|---|---|
| pedido, pedido_revision | pedidos-service | MySQL `pedidosdb` |
| producto, stock | inventario-service (Jakarta) | SQL Server |

Reportes y Web no escriben datos: Reportes consulta a Pedidos por HTTP (revisiones) y la Web solo llama al Gateway.

## 1. Revisión (solo MySQL): atomicidad local
`PedidoRevisionServiceImpl.revisar` es `@Transactional`: `UPDATE pedido SET revisado = TRUE WHERE id = ? AND revisado = FALSE` + `INSERT INTO pedido_revision`. Si el INSERT falla, se revierte el UPDATE (prueba `siFallaElInsertSeRevierteElUpdateYNoQuedaFila`, caso C6). Revisar **no altera el stock** ni llama a Inventario. La concurrencia se controla con la actualización condicional (1 fila afectada) y la restricción `UNIQUE (pedido_id)`; el perdedor recibe 409.

## 2. Registro (MySQL + SQL Server): límite transaccional
`registrarPedido` primero reserva stock en Jakarta (HTTP, transacción y base propias) y luego guarda en MySQL.

| Escenario | Resultado | Tratamiento |
|---|---|---|
| Reserva OK y MySQL OK | Consistente (C1) | — |
| Reserva falla (4xx) | No hay pedido | 400 al cliente |
| Reserva falla (5xx/timeout) | **Resultado incierto**: la reserva pudo ejecutarse | 503 «comprobar su resultado antes de repetir»; **no se repite automáticamente** el POST |
| **Reserva OK y luego falla MySQL** | **Stock descontado sin pedido** (inconsistencia) | `@Transactional` no revierte una llamada HTTP remota. Hoy requiere conciliación manual (comparar stock vs. pedidos) |

## 3. Mitigaciones posibles (no implementadas; fuera de alcance)
- Compensación: endpoint de liberación de reserva en Inventario (patrón Saga).
- Outbox + reintentos con idempotencia: clave de idempotencia en la reserva para poder repetir sin duplicar.
- Reserva en dos fases (reservar → confirmar → expirar reservas huérfanas).

## 4. Deuda documentada
Las lecturas históricas de Reportes por JDBC directo a MySQL se mantienen (permitido por la EI); solo las consultas de revisión migraron a contrato HTTP.
