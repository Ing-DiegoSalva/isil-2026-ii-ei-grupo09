package com.isil.pe.controller;

import com.isil.pe.controller.dto.PedidoRevisionDto;
import com.isil.pe.controller.dto.RevisionRequest;
import com.isil.pe.controller.dto.RevisionResponse;
import com.isil.pe.service.PedidoRevisionService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Contrato REST de revision.
 * POST /{id}/revisiones es publico via Gateway; GET /revisiones es de uso interno
 * (lo consume Reportes) y NO tiene ruta publica en el Gateway.
 */
@RestController
@RequestMapping("/api/v1/pedidos")
public class PedidoRevisionApiController {

  private final PedidoRevisionService service;

  public PedidoRevisionApiController(PedidoRevisionService service) {
    this.service = service;
  }

  @PostMapping("/{id}/revisiones")
  @ResponseStatus(HttpStatus.CREATED)
  public RevisionResponse revisar(@PathVariable("id") long id,
      @RequestBody RevisionRequest request) {
    return service.revisar(id, request.observacion());
  }

  @GetMapping("/revisiones")
  public List<PedidoRevisionDto> listar(
      @RequestParam(name = "estado", required = false) String estado) {
    return service.listar(estado);
  }
}
