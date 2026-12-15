# Guía para ejecutar C1–C7 y capturar evidencia

Variable: `baseGateway=http://localhost:18080`. Datos de prueba conocidos (no usar datos reales).
Para cada caso registrar **esperado / observado / PASS-FAIL / evidencia** en la matriz del informe.

| Caso | Pasos | Evidencia a capturar |
|---|---|---|
| **C1 Registro integrado** | 1) Antes: `SELECT stock FROM ...` en SQL Server para el producto y `GET /api/v1/inventario/productos/codigo/LAP-001/stock`. 2) `POST /api/v1/pedidos` (Postman req. 01) o crear desde la Web. 3) Después: mismo stock y `SELECT id,total FROM pedido ORDER BY id DESC LIMIT 1` en MySQL. | Respuesta 201, ID/total = fila MySQL, stock antes y después (−cantidad) |
| **C2 Revisión válida** | Postman req. 03. Luego `SELECT revisado FROM pedido WHERE id=?` y `SELECT * FROM pedido_revision WHERE pedido_id=?`; abrir `/supervision/pedidos?estado=REVISADO` y `GET /api/v1/reportes/revisiones?estado=REVISADO` | 201, `revisado=1`, 1 fila única, JSP y Reportes con el mismo ID |
| **C3 Duplicada** | Postman req. 04 (mismo ID). Repetir las consultas de C2 | 409; observación original y `COUNT(*)=1` sin cambio |
| **C4 Validaciones** | Req. 05 (observación vacía → 400), 06 (ID inexistente → 404), 07 (estado inválido → 400) | Códigos + `SELECT revisado` del pendiente = 0 y sin fila nueva |
| **C5 Contrato de consulta** | Req. 08, 09, 10, 11 con ≥1 pendiente y ≥1 revisado | Filtros, totales y porcentaje coherentes |
| **C6 Rollback local** | `mvn test` en pedidos-service (`siFallaElInsertSeRevierteElUpdateYNoQuedaFila`) | Salida de Maven con la prueba en verde |
| **C7 Descubrimiento y balanceo** | Eureka `http://localhost:8761` (Gateway, Pedidos, Reportes UP); `/actuator/health` en 8761, 18080, 8085, 8083 y 8081 (en Web requiere login); req. 12, 13 y 14 | Capturas de Eureka y health `UP`, stock público 200, reserva y GET interno **no publicados** |

## Comandos útiles
```sql
-- MySQL
SELECT id, revisado FROM pedido ORDER BY id DESC LIMIT 5;
SELECT * FROM pedido_revision ORDER BY id DESC LIMIT 5;
SELECT pedido_id, COUNT(*) FROM pedido_revision GROUP BY pedido_id HAVING COUNT(*) > 1; -- debe estar vacío
```
```bash
curl -s http://localhost:18080/actuator/health
curl -s http://localhost:8085/actuator/health
curl -s http://localhost:8083/pedidos-reportes-service/actuator/health
curl -s http://localhost:8761/actuator/health
```
Adjuntar también: resultado del **Runner** de Postman (15 requests en verde) y la salida de `mvn test` de los tres proyectos.
