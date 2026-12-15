package com.isil.pe.controller.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Fila del listado interno de revisiones.
 * observacion y fechaRevision son null mientras el pedido esta pendiente.
 */
public record PedidoRevisionDto(long pedidoId, String cliente, String productoCodigo,
                                BigDecimal total, boolean revisado, String observacion,
                                LocalDateTime fechaRevision) {
}
