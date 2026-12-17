# Evaluación Integral · DAEA 4622 · Revisión distribuida de pedidos

Desarrollo de Aplicaciones Empresariales Avanzado · ISIL · 2026-20
Grupo 09 — Gomez Moncada Ayrton Josimar · Salva Puerta Diego Fernando

Evolución del Sistema de Pedidos a una solución distribuida: la **revisión transaccional de pedidos (núcleo de la PA4)** vive en `pedidos-service`, se consume por contratos REST mediante **Eureka + API Gateway**, y se supervisa desde una vista JSP. Interoperabilidad **Spring Boot ↔ Jakarta EE (WildFly)** vía HTTP/JSON, con **MySQL** (Pedidos) y **SQL Server** (Inventario).

## Repositorio

| Dato | Valor |
|---|---|
| URL | `https://github.com/Ing-DiegoSalva/isil-2026-ii-ei-grupo09` |
| Rama evaluada | `feature/ei-grupo-09` |
| Hash inicial (ZIP del docente) | `ba13ea4` (`ba13ea43a4f0a0805a2168bdfbcb7ff9ad99e64b`) |
| Hash final | último commit de la rama `feature/ei-grupo-09` (el hash exacto figura en el informe PDF) |
| Video | enlace indicado en el informe PDF |

## Proyectos (6)

| Proyecto | Carpeta | Puerto / contexto | Tecnología | Datos |
|---|---|---|---|---|
| discovery-server | `discovery-server` | 8761 | Eureka Server | — |
| api-gateway | `api-gateway` | 18080 | Spring Cloud Gateway MVC | — |
| inventario-service | `inventario-service` | 8082 `/inventario-service` | Jakarta EE / WildFly | SQL Server |
| pedidos-service | `pedidos-service` | 8085 | Spring Boot REST | MySQL `pedidosdb` (escribe) |
| pedidos-reportes-service | `pedidos-reportes-service` | 8083 `/pedidos-reportes-service` | Spring Boot REST | consulta Pedidos por HTTP |
| pedidos-web-client | `pedidos-web-client` | 8081 `/sistema-pedidos` | Spring MVC + JSP + Security | — |

> El Gateway usa el puerto **18080** (prevalece el ZIP del docente sobre 8080 de las diapositivas).

## Requisitos y versiones

Java 21 · Maven · Spring Boot 4.1.1 · Spring Cloud 2025.1.5 · MySQL 8 · SQL Server Express (TCP/IP en 1433) · WildFly (lo aprovisiona el plugin Maven de Inventario) · Postman · IntelliJ IDEA.

## Preparación de datos

1. **SQL Server (Inventario):** ejecutar `inventario-service/database/01_crear_inventario.sql` y configurar el datasource según el README de ese módulo.
2. **MySQL (Pedidos):** `CREATE DATABASE IF NOT EXISTS pedidosdb CHARACTER SET utf8mb4;` y crear los usuarios de laboratorio según el material de clase.
3. Arrancar **pedidos-service una vez** (Hibernate valida/crea la tabla `pedido`) y luego ejecutar la migración **reproducible e idempotente**:
   `pedidos-service/database/ei_revision_pedidos.sql`
   Añade `pedido.revisado` (FALSE por defecto) y la tabla `pedido_revision` (`pedido_id` UNIQUE + FK). Se puede ejecutar varias veces.

## Variables de entorno

| Variable | Proyecto | Valor por defecto / ejemplo |
|---|---|---|
| `DB_URL` | pedidos-service, reportes | `jdbc:mysql://localhost:3306/pedidosdb?serverTimezone=America/Lima` |
| `DB_USERNAME`, `DB_PASSWORD` | pedidos-service, reportes | usuarios locales de laboratorio (definirlos en la Run Configuration; no commitear secretos) |
| `EUREKA_URL` | gateway, pedidos, reportes | `http://localhost:8761/eureka/` |
| `INVENTARIO_URL` | pedidos-service | `http://localhost:8082/inventario-service/api/inventario` |
| `INVENTARIO_ORIGIN` | gateway | `http://localhost:8082` |
| `PEDIDOS_URL` | reportes | `http://pedidos-service` (nombre en Eureka) |
| `GATEWAY_URL` | web | `http://localhost:18080` |
| `PEDIDOS_OPERADOR_PASSWORD`, `PEDIDOS_CONSULTA_PASSWORD` | web | contraseñas de laboratorio de `operador` / `consulta` |

## Orden de arranque

BD (MySQL y SQL Server) → **Inventario** (`mvn clean wildfly:run`; este proyecto no incluye `mvnw`, usar Maven instalado o el wrapper de otro proyecto) y **Eureka** → **Pedidos** y **Reportes** → **Gateway** → **Web**.
Verificar en `http://localhost:8761` que `API-GATEWAY`, `PEDIDOS-SERVICE` y `PEDIDOS-REPORTES-SERVICE` aparezcan **UP**.

## Cambios por proyecto (EI)

| Proyecto | Cambio |
|---|---|
| pedidos-service | `PedidoRevisionJdbcRepository` (JDBC parametrizado, UPDATE condicional), `PedidoRevisionServiceImpl` (`@Transactional`), `PedidoRevisionApiController`, excepciones 404/409 en `PedidoApiAdvice`, script SQL, pruebas JUnit |
| api-gateway | Ruta `pedidos-revision`: solo `POST /api/v1/pedidos/{id}/revisiones` → `lb://pedidos-service`. Se conservan las rutas previas. No se publica el GET interno ni la reserva de Inventario |
| pedidos-reportes-service | `PedidosRestClient` (`RestClient` con resolución por Eureka (`DiscoveryClient`), DTO propio), `RevisionReporteService` (estadísticas), `PedidoRevisionReporteController`, 400/503; **ya no lee tablas de revisión de MySQL** |
| pedidos-web-client | `PedidoSupervisionController` + `supervision-pedidos.jsp` (PRG, CSRF, roles), `PedidoReporteClient` ampliado, `PedidoRemotoService.revisarPedido` vía Gateway |
| inventario-service, discovery-server | Sin cambios |

**Origen del código reutilizado:** núcleo de la PA4 de Diego Salva (rama `feature/pa4-salva`: `PedidoRevisionJdbcRepository`, `PedidoRevisionServiceImpl`, script `pa4_revision_pedido.sql`, JSP de supervisión y pruebas de rollback). Cambios nuevos en la EI: migración a pedidos-service, contrato HTTP 201/400/404/409 con DTO, listado interno con filtro, consumo de Reportes por HTTP (sin JDBC), Gateway, script idempotente y pruebas.

## Contratos REST (todas las llamadas por `http://localhost:18080`)

| API | Resultado |
|---|---|
| `POST /api/v1/pedidos/{id}/revisiones` | `201` DTO · `400` datos inválidos · `404` ID inexistente · `409` duplicado |
| `GET /api/v1/reportes/revisiones?estado=PENDIENTE\|REVISADO` (sin `estado` = todos) | `200` lista · `400` estado inválido · `503` Pedidos no disponible |
| `GET /api/v1/reportes/estadisticas/revisiones` | `200` totales y porcentaje · `503` |
| *(interno, sin ruta pública)* `GET pedidos-service:8085/api/v1/pedidos/revisiones?estado=` | `200` lista · `400` |

```jsonc
// POST /api/v1/pedidos/12/revisiones
{ "observacion": "Conforme" }
// 201
{ "pedidoId": 12, "revisado": true, "observacion": "Conforme", "fechaRevision": "2026-12-15T10:30:00.123456" }

// GET /api/v1/reportes/revisiones?estado=PENDIENTE  -> 200
[ { "pedidoId": 13, "cliente": "Ana", "productoCodigo": "LAP-001", "total": 2500.00,
    "revisado": false, "observacion": null, "fechaRevision": null } ]

// GET /api/v1/reportes/estadisticas/revisiones -> 200
{ "totalPedidos": 3, "totalRevisados": 1, "totalPendientes": 2, "porcentajeRevisado": 33.33 }
```

Vista web: `http://localhost:8081/sistema-pedidos/supervision/pedidos` (`operador` revisa; `consulta` solo consulta).

## Pruebas

```bash
# En cada proyecto Spring modificado (PowerShell, desde la raíz del repositorio)
cd pedidos-service            && .\mvnw.cmd test   # 5 pruebas nuevas (commit, rollback, 409, 400/404, listado)
cd pedidos-reportes-service   && .\mvnw.cmd test   # cliente HTTP, servicio, contrato 400/503
cd pedidos-web-client          && .\mvnw.cmd test   # supervisión: roles, CSRF, PRG, errores
```

**Postman:** importar `postman/EI_4622.postman_collection.json` y `postman/EI_4622.local.postman_environment.json`, seleccionar el entorno `EI 4622 local` y ejecutar con **Runner** en orden (15 requests con aserciones, variable `baseGateway`). Cada corrida registra pedidos nuevos y descuenta stock: para repetir la prueba desde cero, reejecutar `inventario-service/database/02_reset_stock_demo.sql` y limpiar MySQL (`DELETE FROM pedido_revision; DELETE FROM pedido;`).

Casos C1–C7 y cómo capturar la evidencia: `docs/GUIA_EVIDENCIAS_C1_C7.md`.

## Consistencia entre MySQL y SQL Server, y limitaciones

Ver `docs/ANALISIS_CONSISTENCIA.md`. Resumen: `@Transactional` solo cubre MySQL; la reserva en Jakarta es una llamada HTTP remota que no se revierte, por lo que si la reserva se confirma y luego falla MySQL puede quedar stock reservado sin pedido. No se reintenta automáticamente el POST de reserva ni el de revisión tras un timeout; se informa «resultado no confirmado» y se verifica antes de repetir.

Fuera de alcance (solo análisis de riesgo): C#/.NET, Azure, Docker, Kubernetes, Kafka, Saga/Outbox, OAuth/JWT, migración de todas las consultas históricas de Reportes, registro de Jakarta en Eureka. Las lecturas históricas de Reportes vía JDBC permanecen como deuda técnica documentada.

## Estructura del repositorio

```
discovery-server/   api-gateway/   inventario-service/
pedidos-service/    pedidos-reportes-service/   pedidos-web-client/
postman/  docs/  README.md
```
Excluidos: `target/`, binarios innecesarios, secretos y datos personales.
