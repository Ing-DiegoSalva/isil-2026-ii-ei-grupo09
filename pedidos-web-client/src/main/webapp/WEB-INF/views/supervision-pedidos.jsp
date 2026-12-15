<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Supervisión de pedidos</title>
    <c:url var="cssUrl" value="/assets/css/app.css"/>
    <link rel="stylesheet" href="${cssUrl}">
    <style>
        .ok { color: #166534; background: #dcfce7; padding: .5rem .75rem; border-radius: 6px; }
        .ko { color: #991b1b; background: #fee2e2; padding: .5rem .75rem; border-radius: 6px; }
        table { border-collapse: collapse; width: 100%; }
        th, td { border: 1px solid #ccc; padding: .4rem .6rem; text-align: left; vertical-align: top; }
        nav a { margin-right: 1rem; }
    </style>
</head>
<body>
<main>
    <c:url var="pedidosUrl" value="/pedidos"/>
    <c:url var="todosUrl" value="/supervision/pedidos"/>
    <c:url var="pendientesUrl" value="/supervision/pedidos"><c:param name="estado" value="PENDIENTE"/></c:url>
    <c:url var="revisadosUrl" value="/supervision/pedidos"><c:param name="estado" value="REVISADO"/></c:url>
    <c:set var="esOperador" value="${pageContext.request.isUserInRole('OPERADOR')}"/>

    <h1>Supervisión de pedidos</h1>
    <p><a href="${pedidosUrl}">Volver a Pedidos</a></p>

    <nav aria-label="Filtrar pedidos">
        <a href="${todosUrl}">Todos</a>
        <a href="${pendientesUrl}">Pendientes</a>
        <a href="${revisadosUrl}">Revisados</a>
    </nav>

    <c:if test="${not empty mensaje}"><p class="ok" role="status"><c:out value="${mensaje}"/></p></c:if>
    <c:if test="${not empty errorRevision}"><p class="ko" role="alert"><c:out value="${errorRevision}"/></p></c:if>
    <c:if test="${not empty errorFiltro}"><p class="ko" role="alert"><c:out value="${errorFiltro}"/></p></c:if>

    <c:choose>
        <c:when test="${not empty errorReportes}">
            <p class="ko" role="alert"><c:out value="${errorReportes}"/></p>
        </c:when>
        <c:otherwise>
            <h2>Resumen</h2>
            <dl>
                <dt>Total de pedidos</dt><dd><c:out value="${estadisticas.totalPedidos}"/></dd>
                <dt>Revisados</dt><dd><c:out value="${estadisticas.totalRevisados}"/></dd>
                <dt>Pendientes</dt><dd><c:out value="${estadisticas.totalPendientes}"/></dd>
                <dt>Porcentaje revisado</dt><dd><c:out value="${estadisticas.porcentajeRevisado}"/> %</dd>
            </dl>

            <h2>Pedidos: <c:out value="${empty estado ? 'TODOS' : estado}"/></h2>
            <table>
                <thead>
                <tr>
                    <th scope="col">ID</th>
                    <th scope="col">Cliente</th>
                    <th scope="col">Producto</th>
                    <th scope="col">Total</th>
                    <th scope="col">Estado</th>
                    <th scope="col">Observación</th>
                    <th scope="col">Fecha de revisión</th>
                    <th scope="col">Acción</th>
                </tr>
                </thead>
                <tbody>
                <c:forEach var="p" items="${pedidos}">
                    <tr>
                        <td><c:out value="${p.pedidoId}"/></td>
                        <td><c:out value="${p.cliente}"/></td>
                        <td><c:out value="${p.productoCodigo}"/></td>
                        <td>S/ <c:out value="${p.total}"/></td>
                        <td><c:out value="${p.revisado ? 'REVISADO' : 'PENDIENTE'}"/></td>
                        <td><c:out value="${p.observacion}" default="—"/></td>
                        <td><c:out value="${p.fechaRevision}" default="—"/></td>
                        <td>
                            <c:choose>
                                <c:when test="${esOperador and not p.revisado}">
                                    <c:url var="revisarUrl" value="/supervision/pedidos/${p.pedidoId}/revisar"/>
                                    <form method="post" action="${revisarUrl}">
                                        <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}">
                                        <label for="obs-${p.pedidoId}">Observación</label><br>
                                        <textarea id="obs-${p.pedidoId}" name="observacion" rows="2" maxlength="500" required></textarea><br>
                                        <button type="submit">Revisar pedido</button>
                                    </form>
                                </c:when>
                                <c:otherwise>—</c:otherwise>
                            </c:choose>
                        </td>
                    </tr>
                </c:forEach>
                <c:if test="${empty pedidos}">
                    <tr><td colspan="8">No hay pedidos en este estado.</td></tr>
                </c:if>
                </tbody>
            </table>
        </c:otherwise>
    </c:choose>
</main>
</body>
</html>
