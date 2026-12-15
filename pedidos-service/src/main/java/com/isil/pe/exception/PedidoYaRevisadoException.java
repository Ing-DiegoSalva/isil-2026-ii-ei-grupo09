package com.isil.pe.exception;

/** El pedido ya tiene una revision registrada (se traduce a HTTP 409). */
public class PedidoYaRevisadoException extends RuntimeException {

  public PedidoYaRevisadoException(long pedidoId) {
    super("El pedido " + pedidoId + " ya fue revisado.");
  }
}
