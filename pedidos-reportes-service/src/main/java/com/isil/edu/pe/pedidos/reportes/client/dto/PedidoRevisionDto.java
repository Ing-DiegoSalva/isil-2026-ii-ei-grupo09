package com.isil.edu.pe.pedidos.reportes.client.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** DTO propio de Reportes (no se comparten entidades JPA entre proyectos). */
public record PedidoRevisionDto(long pedidoId, String cliente, String productoCodigo,
                                BigDecimal total, boolean revisado, String observacion,
                                LocalDateTime fechaRevision) {
}
