package com.isil.pe.repository;

import com.isil.pe.controller.dto.PedidoRevisionDto;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Repositorio JDBC parametrizado de la revision de pedidos.
 * Todas las sentencias usan marcadores ?, sin concatenar valores.
 * Origen: nucleo de la PA4 (PedidoRevisionJdbcRepository), adaptado a pedidos-service.
 */
@Repository
public class PedidoRevisionJdbcRepository {

  private final JdbcTemplate jdbcTemplate;

  public PedidoRevisionJdbcRepository(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  /**
   * Actualizacion condicional: solo cambia si el pedido existe y sigue pendiente.
   * Protege contra revisiones concurrentes duplicadas.
   *
   * @return true si se marco como revisado (1 fila afectada)
   */
  public boolean marcarRevisadoSiPendiente(long pedidoId) {
    return jdbcTemplate.update(
        "UPDATE pedido SET revisado = TRUE WHERE id = ? AND revisado = FALSE", pedidoId) == 1;
  }

  public boolean existePedido(long pedidoId) {
    return Boolean.TRUE.equals(jdbcTemplate.queryForObject(
        "SELECT EXISTS (SELECT 1 FROM pedido WHERE id = ?)", Boolean.class, pedidoId));
  }

  public void insertarRevision(long pedidoId, String observacion, LocalDateTime fechaRevision) {
    jdbcTemplate.update(
        "INSERT INTO pedido_revision (pedido_id, observacion, fecha_revision) VALUES (?, ?, ?)",
        pedidoId, observacion, Timestamp.valueOf(fechaRevision));
  }

  /**
   * Lista pedidos con su revision (LEFT JOIN).
   *
   * @param revisado null = todos; TRUE = revisados; FALSE = pendientes
   */
  public List<PedidoRevisionDto> listar(Boolean revisado) {
    String base = """
        SELECT p.id, p.cliente, p.producto_codigo, p.total, p.revisado,
               r.observacion, r.fecha_revision
        FROM pedido p
        LEFT JOIN pedido_revision r ON r.pedido_id = p.id
        """;
    String orden = " ORDER BY p.id DESC";

    if (revisado == null) {
      return jdbcTemplate.query(base + orden, (rs, i) -> mapear(rs));
    }
    return jdbcTemplate.query(base + " WHERE p.revisado = ?" + orden,
        (rs, i) -> mapear(rs), revisado);
  }

  private PedidoRevisionDto mapear(java.sql.ResultSet rs) throws java.sql.SQLException {
    Timestamp fecha = rs.getTimestamp("fecha_revision");
    return new PedidoRevisionDto(
        rs.getLong("id"),
        rs.getString("cliente"),
        rs.getString("producto_codigo"),
        rs.getBigDecimal("total"),
        rs.getBoolean("revisado"),
        rs.getString("observacion"),
        fecha == null ? null : fecha.toLocalDateTime());
  }
}
