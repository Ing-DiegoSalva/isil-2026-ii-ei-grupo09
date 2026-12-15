package com.isil.edu.pe.pedidos.reportes.exception;

/** El filtro estado no es PENDIENTE ni REVISADO (se traduce a HTTP 400). */
public class EstadoRevisionInvalidoException extends RuntimeException {

  public EstadoRevisionInvalidoException(String estado) {
    super("Estado inválido: '" + estado + "'. Valores permitidos: PENDIENTE o REVISADO.");
  }
}
