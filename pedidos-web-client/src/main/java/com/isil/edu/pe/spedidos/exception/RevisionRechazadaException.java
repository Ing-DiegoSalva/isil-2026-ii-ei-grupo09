package com.isil.edu.pe.spedidos.exception;

/**
 * El servicio de Pedidos rechazo la revision (400, 404 o 409).
 * El mensaje es comprensible para el usuario y no contiene trazas tecnicas.
 */
public class RevisionRechazadaException extends RuntimeException {

  public RevisionRechazadaException(String message) {
    super(message);
  }
}
