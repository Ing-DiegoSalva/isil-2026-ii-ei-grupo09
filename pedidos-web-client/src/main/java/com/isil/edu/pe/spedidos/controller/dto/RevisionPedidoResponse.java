package com.isil.edu.pe.spedidos.controller.dto;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/** Respuesta 201 de la revision. */
@Getter
@Setter
public class RevisionPedidoResponse {

  private long pedidoId;

  private boolean revisado;

  private String observacion;

  private LocalDateTime fechaRevision;
}
