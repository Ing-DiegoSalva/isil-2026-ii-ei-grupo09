package com.isil.edu.pe.spedidos.client.reportes;

import com.isil.edu.pe.spedidos.client.reportes.dto.EstadisticasRevisionResponse;
import com.isil.edu.pe.spedidos.client.reportes.dto.PedidoReporteResponse;
import com.isil.edu.pe.spedidos.client.reportes.dto.PedidoRevisionReporteResponse;
import com.isil.edu.pe.spedidos.client.reportes.dto.ProductoVendidoResponse;
import com.isil.edu.pe.spedidos.client.reportes.dto.ResumenPedidosResponse;
import java.util.List;

public interface PedidoReporteClient {

  ResumenPedidosResponse obtenerResumen();

  List<PedidoReporteResponse> buscarPorCliente(String cliente);

  List<ProductoVendidoResponse> listarProductosMasVendidos();

  /**
   * Lista pedidos con su estado de revision (via Gateway -> Reportes -> Pedidos).
   *
   * @param estado null para todos, o PENDIENTE / REVISADO
   */
  List<PedidoRevisionReporteResponse> listarRevisiones(String estado);

  /** Resumen de revisiones: totales y porcentaje revisado. */
  EstadisticasRevisionResponse obtenerEstadisticasRevisiones();
}
