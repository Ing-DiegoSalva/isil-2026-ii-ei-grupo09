package com.isil.edu.pe.pedidos.reportes.exception;

import com.isil.edu.pe.pedidos.reportes.client.PedidosNoDisponibleException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Traduce errores de las consultas de revision a HTTP 400 y 503. */
@RestControllerAdvice
public class RevisionReporteExceptionHandler {

  @ExceptionHandler(EstadoRevisionInvalidoException.class)
  public ProblemDetail estadoInvalido(EstadoRevisionInvalidoException e) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
  }

  @ExceptionHandler(PedidosNoDisponibleException.class)
  public ProblemDetail pedidosNoDisponible(PedidosNoDisponibleException e) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
        "El servicio de pedidos no está disponible. Intente nuevamente más tarde.");
  }
}
