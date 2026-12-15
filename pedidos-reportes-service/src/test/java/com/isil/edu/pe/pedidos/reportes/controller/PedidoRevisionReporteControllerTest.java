package com.isil.edu.pe.pedidos.reportes.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.isil.edu.pe.pedidos.reportes.client.PedidosClient;
import com.isil.edu.pe.pedidos.reportes.client.PedidosNoDisponibleException;
import com.isil.edu.pe.pedidos.reportes.client.dto.PedidoRevisionDto;
import com.isil.edu.pe.pedidos.reportes.exception.RevisionReporteExceptionHandler;
import com.isil.edu.pe.pedidos.reportes.service.RevisionReporteService;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class PedidoRevisionReporteControllerTest {

  private MockMvc mvc(PedidosClient cliente) {
    return MockMvcBuilders
        .standaloneSetup(new PedidoRevisionReporteController(new RevisionReporteService(cliente)))
        .setControllerAdvice(new RevisionReporteExceptionHandler())
        .build();
  }

  @Test
  void listaRevisionesConFiltroValido() throws Exception {
    PedidosClient cliente = estado -> List.of(new PedidoRevisionDto(
        5L, "Ana", "LAP-001", new BigDecimal("100.00"), false, null, null));

    mvc(cliente).perform(get("/api/v1/pedidos/revisiones").param("estado", "PENDIENTE"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].pedidoId").value(5))
        .andExpect(jsonPath("$[0].revisado").value(false));
  }

  @Test
  void estadoInvalidoDevuelve400() throws Exception {
    mvc(estado -> List.of()).perform(get("/api/v1/pedidos/revisiones").param("estado", "XYZ"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void devuelve503SiPedidosNoEstaDisponible() throws Exception {
    PedidosClient caido = estado -> {
      throw new PedidosNoDisponibleException("caído", null);
    };

    mvc(caido).perform(get("/api/v1/pedidos/revisiones"))
        .andExpect(status().isServiceUnavailable());
    mvc(caido).perform(get("/api/v1/pedidos/estadisticas/revisiones"))
        .andExpect(status().isServiceUnavailable());
  }

  @Test
  void estadisticasDevuelve200ConTotalesYPorcentaje() throws Exception {
    PedidosClient cliente = estado -> List.of(
        new PedidoRevisionDto(1L, "A", "X", BigDecimal.TEN, true, "ok", null),
        new PedidoRevisionDto(2L, "B", "X", BigDecimal.TEN, false, null, null));

    mvc(cliente).perform(get("/api/v1/pedidos/estadisticas/revisiones"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.totalPedidos").value(2))
        .andExpect(jsonPath("$.totalRevisados").value(1))
        .andExpect(jsonPath("$.totalPendientes").value(1))
        .andExpect(jsonPath("$.porcentajeRevisado").value(50.0));
  }
}
