package com.isil.edu.pe.pedidos.reportes.client;

/** pedidos-service no responde o devolvio un error (se traduce a HTTP 503). */
public class PedidosNoDisponibleException extends RuntimeException {

  public PedidosNoDisponibleException(String message, Throwable cause) {
    super(message, cause);
  }
}
