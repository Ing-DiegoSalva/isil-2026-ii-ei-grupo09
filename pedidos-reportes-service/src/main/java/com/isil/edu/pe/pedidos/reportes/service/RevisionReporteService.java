package com.isil.edu.pe.pedidos.reportes.service;

import com.isil.edu.pe.pedidos.reportes.client.PedidosClient;
import com.isil.edu.pe.pedidos.reportes.client.dto.EstadisticasRevisionDto;
import com.isil.edu.pe.pedidos.reportes.client.dto.PedidoRevisionDto;
import com.isil.edu.pe.pedidos.reportes.exception.EstadoRevisionInvalidoException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;

/**
 * Consultas de revision en Reportes. No lee tablas de revision de MySQL:
 * obtiene los datos de pedidos-service por HTTP (desacoplamiento).
 * El calculo de estadisticas se hace aqui (Service), no en el Gateway.
 */
@Service
public class RevisionReporteService {

  private final PedidosClient pedidosClient;

  public RevisionReporteService(PedidosClient pedidosClient) {
    this.pedidosClient = pedidosClient;
  }

  /**
   * @param estado null = todos; PENDIENTE o REVISADO (sin distinguir mayusculas)
   * @throws EstadoRevisionInvalidoException si el estado no es valido (no se llama a Pedidos)
   */
  public List<PedidoRevisionDto> listar(String estado) {
    return pedidosClient.listarRevisiones(normalizar(estado));
  }

  public EstadisticasRevisionDto estadisticas() {
    List<PedidoRevisionDto> todos = pedidosClient.listarRevisiones(null);

    long total = todos.size();
    long revisados = todos.stream().filter(PedidoRevisionDto::revisado).count();
    long pendientes = total - revisados;

    BigDecimal porcentaje = total == 0
        ? BigDecimal.ZERO.setScale(2)
        : BigDecimal.valueOf(revisados).multiply(BigDecimal.valueOf(100))
            .divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP);

    return new EstadisticasRevisionDto(total, revisados, pendientes, porcentaje);
  }

  private String normalizar(String estado) {
    if (estado == null) {
      return null;
    }
    String valor = estado.trim().toUpperCase(Locale.ROOT);
    if (!valor.equals("PENDIENTE") && !valor.equals("REVISADO")) {
      throw new EstadoRevisionInvalidoException(estado);
    }
    return valor;
  }
}
