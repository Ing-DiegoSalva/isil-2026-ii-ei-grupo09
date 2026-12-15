package com.isil.edu.pe.spedidos.client.reportes.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/**
 * Fila de GET /api/v1/reportes/revisiones (via Gateway).
 * Usa getters JavaBean (Lombok) para poder leerse desde JSP/EL: ${p.pedidoId}.
 * observacion y fechaRevision son null mientras el pedido esta pendiente.
 */
@Getter
@Setter
public class PedidoRevisionReporteResponse {

  private long pedidoId;

  private String cliente;

  private String productoCodigo;

  private BigDecimal total;

  private boolean revisado;

  private String observacion;

  private LocalDateTime fechaRevision;
}
