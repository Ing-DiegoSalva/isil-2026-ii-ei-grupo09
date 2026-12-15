package com.isil.edu.pe.pedidos.reportes.controller;

import com.isil.edu.pe.pedidos.reportes.client.dto.EstadisticasRevisionDto;
import com.isil.edu.pe.pedidos.reportes.client.dto.PedidoRevisionDto;
import com.isil.edu.pe.pedidos.reportes.service.RevisionReporteService;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Rutas internas de Reportes (el Gateway las publica reescritas):
 *  GET /api/v1/reportes/revisiones             -> /pedidos-reportes-service/api/v1/pedidos/revisiones
 *  GET /api/v1/reportes/estadisticas/revisiones -> /pedidos-reportes-service/api/v1/pedidos/estadisticas/revisiones
 */
@RestController
@RequestMapping(value = "/api/v1/pedidos", produces = MediaType.APPLICATION_JSON_VALUE)
public class PedidoRevisionReporteController {

  private final RevisionReporteService service;

  public PedidoRevisionReporteController(RevisionReporteService service) {
    this.service = service;
  }

  @GetMapping("/revisiones")
  public List<PedidoRevisionDto> listarRevisiones(
      @RequestParam(name = "estado", required = false) String estado) {
    return service.listar(estado);
  }

  @GetMapping("/estadisticas/revisiones")
  public EstadisticasRevisionDto estadisticasRevisiones() {
    return service.estadisticas();
  }
}
