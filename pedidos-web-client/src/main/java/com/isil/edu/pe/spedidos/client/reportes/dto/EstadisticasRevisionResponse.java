package com.isil.edu.pe.spedidos.client.reportes.dto;

import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

/** Respuesta de GET /api/v1/reportes/estadisticas/revisiones (via Gateway). */
@Getter
@Setter
public class EstadisticasRevisionResponse {

  private long totalPedidos;

  private long totalRevisados;

  private long totalPendientes;

  private BigDecimal porcentajeRevisado;
}
