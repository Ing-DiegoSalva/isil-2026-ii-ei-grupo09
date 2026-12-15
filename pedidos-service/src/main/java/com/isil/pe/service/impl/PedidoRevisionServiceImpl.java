package com.isil.pe.service.impl;

import com.isil.pe.controller.dto.PedidoRevisionDto;
import com.isil.pe.controller.dto.RevisionResponse;
import com.isil.pe.exception.PedidoException;
import com.isil.pe.exception.PedidoNoEncontradoException;
import com.isil.pe.exception.PedidoYaRevisadoException;
import com.isil.pe.repository.PedidoRevisionJdbcRepository;
import com.isil.pe.service.PedidoRevisionService;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Revision transaccional de pedidos (servicio propietario de MySQL).
 *
 * <p>El UPDATE de pedido.revisado y el INSERT en pedido_revision se ejecutan en una
 * unica transaccion local: si falla el INSERT, se revierte el UPDATE. Revisar no
 * modifica el stock ni llama a Inventario.</p>
 */
@Service
public class PedidoRevisionServiceImpl implements PedidoRevisionService {

  static final int MAX_OBSERVACION = 500;

  private final PedidoRevisionJdbcRepository repository;

  public PedidoRevisionServiceImpl(PedidoRevisionJdbcRepository repository) {
    this.repository = repository;
  }

  @Override
  @Transactional
  public RevisionResponse revisar(long pedidoId, String observacion) {
    if (pedidoId <= 0) {
      throw new PedidoException("El ID del pedido debe ser mayor que cero.");
    }
    if (observacion == null || observacion.isBlank()) {
      throw new PedidoException("La observación es obligatoria.");
    }
    String limpia = observacion.strip();
    if (limpia.length() > MAX_OBSERVACION) {
      throw new PedidoException("La observación excede " + MAX_OBSERVACION + " caracteres.");
    }

    if (!repository.marcarRevisadoSiPendiente(pedidoId)) {
      // No se actualizo ninguna fila: o no existe, o ya estaba revisado.
      if (repository.existePedido(pedidoId)) {
        throw new PedidoYaRevisadoException(pedidoId);
      }
      throw new PedidoNoEncontradoException(pedidoId);
    }

    LocalDateTime fecha = LocalDateTime.now().truncatedTo(ChronoUnit.MICROS);
    try {
      repository.insertarRevision(pedidoId, limpia, fecha);
    } catch (DuplicateKeyException e) {
      // Restriccion UNIQUE como segunda barrera ante concurrencia; la transaccion se revierte.
      throw new PedidoYaRevisadoException(pedidoId);
    }
    return new RevisionResponse(pedidoId, true, limpia, fecha);
  }

  @Override
  @Transactional(readOnly = true)
  public List<PedidoRevisionDto> listar(String estado) {
    if (estado == null) {
      return repository.listar(null);
    }
    return switch (estado.trim().toUpperCase(Locale.ROOT)) {
      case "PENDIENTE" -> repository.listar(Boolean.FALSE);
      case "REVISADO" -> repository.listar(Boolean.TRUE);
      default -> throw new PedidoException(
          "Estado inválido. Valores permitidos: PENDIENTE o REVISADO.");
    };
  }
}
