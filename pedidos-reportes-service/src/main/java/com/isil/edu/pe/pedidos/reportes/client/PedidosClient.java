package com.isil.edu.pe.pedidos.reportes.client;

import com.isil.edu.pe.pedidos.reportes.client.dto.PedidoRevisionDto;
import java.util.List;

/** Contrato de consumo de pedidos-service (propietario de los datos de revision). */
public interface PedidosClient {

  /**
   * @param estado null para todos, o PENDIENTE / REVISADO
   * @throws PedidosNoDisponibleException si Pedidos no esta disponible
   */
  List<PedidoRevisionDto> listarRevisiones(String estado);
}
