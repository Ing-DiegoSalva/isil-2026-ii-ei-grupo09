package com.isil.pe.controller.dto;

import java.time.LocalDateTime;

/** Respuesta 201 de una revision registrada. */
public record RevisionResponse(long pedidoId, boolean revisado, String observacion,
                               LocalDateTime fechaRevision) {
}
