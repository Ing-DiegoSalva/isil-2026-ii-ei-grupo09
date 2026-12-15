package com.isil.pe.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.isil.pe.controller.dto.RevisionResponse;
import com.isil.pe.entity.Pedido;
import com.isil.pe.repository.PedidoRepository;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * Pruebas nuevas de la EI sobre pedidos-service (R3):
 * commit real, rollback real y contrato HTTP con MockMvc (201/400/404/409).
 * No usan el servicio de Inventario; trabajan con H2 en modo MySQL.
 */
@SpringBootTest
@ActiveProfiles("test")
class PedidoRevisionIntegracionTest {

  @Autowired
  private PedidoRevisionService revisionService;

  @Autowired
  private PedidoRepository pedidoRepository;

  @Autowired
  private JdbcTemplate jdbcTemplate;

  @Autowired
  private WebApplicationContext context;

  private MockMvc mockMvc;

  @BeforeEach
  void prepararEsquemaYDatos() {
    mockMvc = MockMvcBuilders.webAppContextSetup(context).build();

    // Equivalente H2 del script database/ei_revision_pedidos.sql
    jdbcTemplate.execute(
        "ALTER TABLE pedido ADD COLUMN IF NOT EXISTS revisado BOOLEAN NOT NULL DEFAULT FALSE");
    jdbcTemplate.execute("""
        CREATE TABLE IF NOT EXISTS pedido_revision (
            id BIGINT AUTO_INCREMENT PRIMARY KEY,
            pedido_id BIGINT NOT NULL UNIQUE REFERENCES pedido(id),
            observacion VARCHAR(500) NOT NULL,
            fecha_revision TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
            CONSTRAINT ck_revision_observacion CHECK (observacion <> 'FALLO_PRUEBA')
        )
        """);

    jdbcTemplate.execute("DELETE FROM pedido_revision");
    jdbcTemplate.execute("DELETE FROM pedido");
  }

  // ---- Prueba Java 1: revision valida con commit real ----
  @Test
  void revisionValidaConfirmaElEstadoYLaFilaDeRevision() {
    long id = crearPedidoPendiente("Cliente commit");

    RevisionResponse respuesta = revisionService.revisar(id, "  Conforme  ");

    assertEquals(id, respuesta.pedidoId());
    assertEquals(true, respuesta.revisado());
    assertEquals("Conforme", respuesta.observacion());
    assertEquals(Boolean.TRUE, revisado(id));
    assertEquals(1L, filasRevision(id));
    assertEquals("Conforme", jdbcTemplate.queryForObject(
        "SELECT observacion FROM pedido_revision WHERE pedido_id = ?", String.class, id));
  }

  // ---- Prueba Java 2: rollback real si falla el INSERT despues del UPDATE (C6) ----
  @Test
  void siFallaElInsertSeRevierteElUpdateYNoQuedaFila() {
    long id = crearPedidoPendiente("Cliente rollback");

    // La restriccion CHECK de la tabla de prueba rechaza este texto en el INSERT,
    // cuando el UPDATE de pedido.revisado ya se ejecuto dentro de la transaccion.
    assertThrows(DataIntegrityViolationException.class,
        () -> revisionService.revisar(id, "FALLO_PRUEBA"));

    assertEquals(Boolean.FALSE, revisado(id), "El UPDATE debe haberse revertido");
    assertEquals(0L, filasRevision(id), "No debe existir fila de revision");
  }

  // ---- Prueba Java 3: contrato HTTP con MockMvc: 201 y luego duplicado 409 (C2/C3) ----
  @Test
  void contratoHttpDevuelve201ySegundaRevisionDevuelve409SinCambios() throws Exception {
    long id = crearPedidoPendiente("Cliente http");
    String url = "/api/v1/pedidos/" + id + "/revisiones";

    mockMvc.perform(post(url).contentType(MediaType.APPLICATION_JSON)
            .content("{\"observacion\":\"Conforme\"}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.pedidoId").value((int) id))
        .andExpect(jsonPath("$.revisado").value(true))
        .andExpect(jsonPath("$.observacion").value("Conforme"))
        .andExpect(jsonPath("$.fechaRevision").exists());

    mockMvc.perform(post(url).contentType(MediaType.APPLICATION_JSON)
            .content("{\"observacion\":\"Otra observacion\"}"))
        .andExpect(status().isConflict());

    assertEquals(1L, filasRevision(id));
    assertEquals("Conforme", jdbcTemplate.queryForObject(
        "SELECT observacion FROM pedido_revision WHERE pedido_id = ?", String.class, id));
  }

  // ---- Validaciones (C4): 400 observacion vacia, 404 ID inexistente, sin cambios parciales ----
  @Test
  void observacionVacia400IdInexistente404SinCambiosParciales() throws Exception {
    long id = crearPedidoPendiente("Cliente validaciones");

    mockMvc.perform(post("/api/v1/pedidos/" + id + "/revisiones")
            .contentType(MediaType.APPLICATION_JSON).content("{\"observacion\":\"   \"}"))
        .andExpect(status().isBadRequest());

    mockMvc.perform(post("/api/v1/pedidos/999999999/revisiones")
            .contentType(MediaType.APPLICATION_JSON).content("{\"observacion\":\"Conforme\"}"))
        .andExpect(status().isNotFound());

    assertEquals(Boolean.FALSE, revisado(id));
    assertEquals(0L, jdbcTemplate.queryForObject(
        "SELECT COUNT(*) FROM pedido_revision", Long.class));
  }

  // ---- Consulta interna (C5): filtros PENDIENTE/REVISADO/todos y estado invalido 400 ----
  @Test
  void listadoInternoFiltraPorEstadoYRechazaEstadoInvalido() throws Exception {
    long pendiente = crearPedidoPendiente("Cliente pendiente");
    long revisado = crearPedidoPendiente("Cliente revisado");
    revisionService.revisar(revisado, "Conforme");

    mockMvc.perform(get("/api/v1/pedidos/revisiones").param("estado", "REVISADO"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].pedidoId").value((int) revisado))
        .andExpect(jsonPath("$[0].revisado").value(true))
        .andExpect(jsonPath("$[0].observacion").value("Conforme"));

    mockMvc.perform(get("/api/v1/pedidos/revisiones").param("estado", "PENDIENTE"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].pedidoId").value((int) pendiente))
        .andExpect(jsonPath("$[0].revisado").value(false))
        .andExpect(jsonPath("$[0].observacion").doesNotExist());

    mockMvc.perform(get("/api/v1/pedidos/revisiones"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(2));

    mockMvc.perform(get("/api/v1/pedidos/revisiones").param("estado", "INVALIDO"))
        .andExpect(status().isBadRequest());
  }

  private long crearPedidoPendiente(String cliente) {
    BigDecimal precio = new BigDecimal("100.00");
    return pedidoRepository.saveAndFlush(
        new Pedido(cliente, "LAP-001", "Laptop", precio, 1, precio)).getId();
  }

  private Boolean revisado(long id) {
    return jdbcTemplate.queryForObject(
        "SELECT revisado FROM pedido WHERE id = ?", Boolean.class, id);
  }

  private Long filasRevision(long id) {
    return jdbcTemplate.queryForObject(
        "SELECT COUNT(*) FROM pedido_revision WHERE pedido_id = ?", Long.class, id);
  }
}
