package com.isil.edu.pe.pedidos.reportes.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.isil.edu.pe.pedidos.reportes.client.PedidosClient;
import com.isil.edu.pe.pedidos.reportes.client.dto.PedidoRevisionDto;
import com.isil.edu.pe.pedidos.reportes.exception.EstadoRevisionInvalidoException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class RevisionReporteServiceTest {

  private static PedidoRevisionDto pedido(long id, boolean revisado) {
    return new PedidoRevisionDto(id, "Cliente " + id, "LAP-001", new BigDecimal("100.00"),
        revisado, revisado ? "Conforme" : null, null);
  }

  @Test
  void calculaTotalesYPorcentajeDesdeLaApiDePedidos() {
    PedidosClient cliente = estado -> List.of(pedido(1, true), pedido(2, false), pedido(3, false));

    var stats = new RevisionReporteService(cliente).estadisticas();

    assertEquals(3L, stats.totalPedidos());
    assertEquals(1L, stats.totalRevisados());
    assertEquals(2L, stats.totalPendientes());
    assertEquals(new BigDecimal("33.33"), stats.porcentajeRevisado());
  }

  @Test
  void porcentajeEsCeroSiNoHayPedidos() {
    PedidosClient cliente = estado -> List.of();

    var stats = new RevisionReporteService(cliente).estadisticas();

    assertEquals(0L, stats.totalPedidos());
    assertEquals(0, BigDecimal.ZERO.compareTo(stats.porcentajeRevisado()));
  }

  @Test
  void estadoInvalidoSeRechazaSinLlamarAPedidos() {
    List<String> llamadas = new ArrayList<>();
    PedidosClient cliente = estado -> {
      llamadas.add(estado);
      return List.of();
    };

    assertThrows(EstadoRevisionInvalidoException.class,
        () -> new RevisionReporteService(cliente).listar("INVALIDO"));
    assertTrue(llamadas.isEmpty(), "No debe consultarse Pedidos con un estado inválido");
  }

  @Test
  void normalizaElEstadoAMayusculas() {
    List<String> llamadas = new ArrayList<>();
    PedidosClient cliente = estado -> {
      llamadas.add(estado);
      return List.of();
    };

    new RevisionReporteService(cliente).listar("revisado");

    assertEquals(List.of("REVISADO"), llamadas);
  }
}
