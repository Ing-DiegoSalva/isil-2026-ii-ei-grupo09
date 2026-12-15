package com.isil.pe.exception;

/** El pedido solicitado no existe (se traduce a HTTP 404). */
public class PedidoNoEncontradoException extends RuntimeException {

  public PedidoNoEncontradoException(long pedidoId) {
    super("El pedido " + pedidoId + " no existe.");
  }
}
