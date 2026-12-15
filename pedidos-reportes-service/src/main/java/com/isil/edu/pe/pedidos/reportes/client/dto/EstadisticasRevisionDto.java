package com.isil.edu.pe.pedidos.reportes.client.dto;

import java.math.BigDecimal;

public record EstadisticasRevisionDto(long totalPedidos, long totalRevisados,
                                      long totalPendientes, BigDecimal porcentajeRevisado) {
}
