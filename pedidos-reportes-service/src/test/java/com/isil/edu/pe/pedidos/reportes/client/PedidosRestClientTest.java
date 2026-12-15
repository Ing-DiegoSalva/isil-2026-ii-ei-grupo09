package com.isil.edu.pe.pedidos.reportes.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServiceUnavailable;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.ConnectException;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class PedidosRestClientTest {

  private static final String BASE = "http://pedidos-service";

  private MockRestServiceServer servidor;
  private PedidosRestClient cliente;

  @BeforeEach
  void preparar() {
    RestClient.Builder builder = RestClient.builder().baseUrl(BASE);
    servidor = MockRestServiceServer.bindTo(builder).build();
    cliente = new PedidosRestClient(builder.build());
  }

  @Test
  void leeElListadoFiltradoDesdePedidos() {
    servidor.expect(requestTo(BASE + "/api/v1/pedidos/revisiones?estado=REVISADO"))
        .andExpect(method(HttpMethod.GET))
        .andRespond(withSuccess("""
            [{"pedidoId":7,"cliente":"Ana","productoCodigo":"LAP-001","total":2500.00,
              "revisado":true,"observacion":"Conforme","fechaRevision":"2026-12-14T10:30:00"}]
            """, MediaType.APPLICATION_JSON));

    var lista = cliente.listarRevisiones("REVISADO");

    assertEquals(1, lista.size());
    assertEquals(7L, lista.getFirst().pedidoId());
    assertTrue(lista.getFirst().revisado());
    assertEquals(new BigDecimal("2500.00"), lista.getFirst().total());
    assertEquals(LocalDateTime.of(2026, 12, 14, 10, 30), lista.getFirst().fechaRevision());
    servidor.verify();
  }

  @Test
  void sinFiltroNoEnviaElParametroEstadoYAceptaNulos() {
    servidor.expect(requestTo(BASE + "/api/v1/pedidos/revisiones"))
        .andRespond(withSuccess("""
            [{"pedidoId":8,"cliente":"Luis","productoCodigo":"MON-001","total":300.00,
              "revisado":false,"observacion":null,"fechaRevision":null}]
            """, MediaType.APPLICATION_JSON));

    var lista = cliente.listarRevisiones(null);

    assertEquals(1, lista.size());
    assertNull(lista.getFirst().observacion());
    assertNull(lista.getFirst().fechaRevision());
    servidor.verify();
  }

  @Test
  void informaIndisponibilidadSiPedidosResponde503() {
    servidor.expect(requestTo(BASE + "/api/v1/pedidos/revisiones"))
        .andRespond(withServiceUnavailable());

    assertThrows(PedidosNoDisponibleException.class, () -> cliente.listarRevisiones(null));
    servidor.verify();
  }

  @Test
  void informaIndisponibilidadSiSeRechazaLaConexion() {
    IOException causa = new ConnectException("Conexión rechazada");
    servidor.expect(requestTo(BASE + "/api/v1/pedidos/revisiones"))
        .andRespond(request -> {
          throw causa;
        });

    assertThrows(PedidosNoDisponibleException.class, () -> cliente.listarRevisiones(null));
    servidor.verify();
  }

  @Test
  void sinInstanciasEnEurekaSeInformaComoNoDisponible() {
    RestClient restClient = RestClient.builder().baseUrl(BASE)
        .requestInterceptor((request, body, execution) -> {
          throw new IllegalStateException("No instances available for pedidos-service");
        })
        .build();
    PedidosRestClient sinInstancias = new PedidosRestClient(restClient);

    assertThrows(PedidosNoDisponibleException.class, () -> sinInstancias.listarRevisiones("PENDIENTE"));
  }
}
