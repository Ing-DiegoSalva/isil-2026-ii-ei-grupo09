package com.isil.pe.service;

import com.isil.pe.controller.dto.PedidoRevisionDto;
import com.isil.pe.controller.dto.RevisionResponse;
import java.util.List;

public interface PedidoRevisionService {

  /** Estados validos del filtro de listado. */
  enum EstadoRevision { PENDIENTE, REVISADO }

  /**
   * Revisa un pedido pendiente una sola vez, de forma atomica.
   *
   * @throws com.isil.pe.exception.PedidoException            datos invalidos (400)
   * @throws com.isil.pe.exception.PedidoNoEncontradoException ID inexistente (404)
   * @throws com.isil.pe.exception.PedidoYaRevisadoException   duplicado (409)
   */
  RevisionResponse revisar(long pedidoId, String observacion);

  /**
   * Lista pedidos con su estado de revision.
   *
   * @param estado null = todos; PENDIENTE o REVISADO (sin distinguir mayusculas)
   * @throws com.isil.pe.exception.PedidoException estado invalido (400)
   */
  List<PedidoRevisionDto> listar(String estado);
}
