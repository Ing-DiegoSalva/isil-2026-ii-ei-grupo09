package com.isil.edu.pe.spedidos.controller.dto;

/** Cuerpo enviado al Gateway: POST /api/v1/pedidos/{id}/revisiones. */
public record RevisionPedidoRequest(String observacion) {
}
