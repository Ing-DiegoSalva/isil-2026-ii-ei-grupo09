package com.isil.edu.pe.spedidos.controller;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import com.isil.edu.pe.spedidos.client.reportes.PedidoReporteClient;
import com.isil.edu.pe.spedidos.client.reportes.PedidoReporteNoDisponibleException;
import com.isil.edu.pe.spedidos.client.reportes.dto.EstadisticasRevisionResponse;
import com.isil.edu.pe.spedidos.controller.dto.RevisionPedidoResponse;
import com.isil.edu.pe.spedidos.exception.PedidosRemotoException;
import com.isil.edu.pe.spedidos.exception.RevisionRechazadaException;
import com.isil.edu.pe.spedidos.service.PedidoRemotoService;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/** Supervision: roles, CSRF, PRG y mensajes comprensibles sin trazas tecnicas. */
@SpringBootTest
@ActiveProfiles("test")
class PedidoSupervisionControllerTest {

  private static final String SUPERVISION = "/supervision/pedidos";
  private static final String REVISAR = SUPERVISION + "/1/revisar";
  private static final String OBSERVACION = "Datos verificados";

  @Autowired
  private WebApplicationContext context;

  @MockitoBean
  private PedidoReporteClient reportes;

  @MockitoBean
  private PedidoRemotoService pedidos;

  private MockMvc mockMvc;

  @BeforeEach
  void prepararMvc() {
    mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
  }

  private static EstadisticasRevisionResponse estadisticas() {
    var e = new EstadisticasRevisionResponse();
    e.setTotalPedidos(0);
    e.setPorcentajeRevisado(BigDecimal.ZERO);
    return e;
  }

  @Test
  void consultaPuedeVerLaSupervision() throws Exception {
    var stats = estadisticas();
    when(reportes.listarRevisiones(null)).thenReturn(List.of());
    when(reportes.obtenerEstadisticasRevisiones()).thenReturn(stats);

    mockMvc.perform(get(SUPERVISION).with(user("consulta").roles("CONSULTA")))
        .andExpect(status().isOk())
        .andExpect(view().name("supervision-pedidos"))
        .andExpect(model().attribute("pedidos", List.of()))
        .andExpect(model().attribute("estadisticas", stats));
  }

  @Test
  void operadorRevisaYSeRedirigeConPrgAlListadoDeRevisados() throws Exception {
    when(pedidos.revisarPedido(1L, OBSERVACION)).thenReturn(new RevisionPedidoResponse());

    mockMvc.perform(post(REVISAR)
            .with(user("operador").roles("OPERADOR")).with(csrf())
            .param("observacion", OBSERVACION))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(SUPERVISION + "?estado=REVISADO"))
        .andExpect(flash().attributeExists("mensaje"));

    verify(pedidos).revisarPedido(1L, OBSERVACION);
  }

  @Test
  void consultaNoPuedeRevisarAunqueTengaCsrf() throws Exception {
    mockMvc.perform(post(REVISAR)
            .with(user("consulta").roles("CONSULTA")).with(csrf())
            .param("observacion", OBSERVACION))
        .andExpect(status().isForbidden());

    verifyNoInteractions(pedidos);
  }

  @Test
  void operadorSinCsrfEsRechazado() throws Exception {
    mockMvc.perform(post(REVISAR)
            .with(user("operador").roles("OPERADOR"))
            .param("observacion", OBSERVACION))
        .andExpect(status().isForbidden());

    verifyNoInteractions(pedidos);
  }

  @Test
  void duplicado409SeMuestraComoMensajeComprensible() throws Exception {
    when(pedidos.revisarPedido(anyLong(), anyString()))
        .thenThrow(new RevisionRechazadaException("El pedido ya fue revisado."));

    mockMvc.perform(post(REVISAR)
            .with(user("operador").roles("OPERADOR")).with(csrf())
            .param("observacion", OBSERVACION))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(SUPERVISION))
        .andExpect(flash().attribute("errorRevision", "El pedido ya fue revisado."));
  }

  @Test
  void resultadoNoConfirmadoNoExponeTrazasTecnicas() throws Exception {
    when(pedidos.revisarPedido(anyLong(), anyString()))
        .thenThrow(new PedidosRemotoException(
            "No se pudo confirmar la revisión. Consulte la supervisión antes de reintentar.",
            new RuntimeException("detalle tecnico interno")));

    mockMvc.perform(post(REVISAR)
            .with(user("operador").roles("OPERADOR")).with(csrf())
            .param("observacion", OBSERVACION))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(SUPERVISION))
        .andExpect(flash().attribute("errorRevision",
            "No se pudo confirmar la revisión. Consulte la supervisión antes de reintentar."));
  }

  @Test
  void reportesCaidoMuestra503ConMensajeSinTrazas() throws Exception {
    when(reportes.listarRevisiones(null))
        .thenThrow(new PedidoReporteNoDisponibleException("interno", null));

    mockMvc.perform(get(SUPERVISION).with(user("consulta").roles("CONSULTA")))
        .andExpect(status().isServiceUnavailable())
        .andExpect(view().name("supervision-pedidos"))
        .andExpect(model().attributeExists("errorReportes"));
  }

  @Test
  void estadoInvalidoDevuelve400() throws Exception {
    when(reportes.listarRevisiones(null)).thenReturn(List.of());
    when(reportes.obtenerEstadisticasRevisiones()).thenReturn(estadisticas());

    mockMvc.perform(get(SUPERVISION).param("estado", "XYZ")
            .with(user("consulta").roles("CONSULTA")))
        .andExpect(status().isBadRequest())
        .andExpect(model().attributeExists("errorFiltro"));
  }
}
