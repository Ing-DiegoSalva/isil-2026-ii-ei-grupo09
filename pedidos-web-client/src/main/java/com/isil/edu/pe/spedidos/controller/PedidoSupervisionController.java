package com.isil.edu.pe.spedidos.controller;

import com.isil.edu.pe.spedidos.client.reportes.PedidoReporteClient;
import com.isil.edu.pe.spedidos.client.reportes.PedidoReporteNoDisponibleException;
import com.isil.edu.pe.spedidos.exception.PedidosRemotoException;
import com.isil.edu.pe.spedidos.exception.RevisionRechazadaException;
import com.isil.edu.pe.spedidos.service.PedidoRemotoService;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Vista de supervision. Toda llamada de negocio pasa por el Gateway:
 * lectura -> /api/v1/reportes/..., revision -> POST /api/v1/pedidos/{id}/revisiones.
 * Esta aplicacion no consulta MySQL ni modifica inventario, y no contiene reglas de negocio.
 */
@Controller
@RequestMapping("/supervision/pedidos")
public class PedidoSupervisionController {

  private static final Logger log = LoggerFactory.getLogger(PedidoSupervisionController.class);

  private final PedidoReporteClient reportes;
  private final PedidoRemotoService pedidos;

  public PedidoSupervisionController(PedidoReporteClient reportes, PedidoRemotoService pedidos) {
    this.reportes = reportes;
    this.pedidos = pedidos;
  }

  @GetMapping
  public String mostrar(
      @RequestParam(name = "estado", required = false) String estado,
      Model model,
      HttpServletResponse response) {

    String filtro = null;
    if (estado != null && !estado.isBlank()) {
      String valor = estado.trim().toUpperCase(Locale.ROOT);
      if (valor.equals("PENDIENTE") || valor.equals("REVISADO")) {
        filtro = valor;
      } else {
        response.setStatus(HttpStatus.BAD_REQUEST.value());
        model.addAttribute("errorFiltro",
            "El estado solicitado no es válido. Use Pendientes, Revisados o Todos.");
      }
    }
    model.addAttribute("estado", filtro);

    try {
      model.addAttribute("pedidos", reportes.listarRevisiones(filtro));
      model.addAttribute("estadisticas", reportes.obtenerEstadisticasRevisiones());
    } catch (PedidoReporteNoDisponibleException e) {
      log.warn("Reportes no disponible al cargar la supervisión.", e);
      response.setStatus(HttpStatus.SERVICE_UNAVAILABLE.value());
      model.addAttribute("errorReportes",
          "Reportes no está disponible por el momento. Intente nuevamente.");
    }
    return "supervision-pedidos";
  }

  @PostMapping("/{id}/revisar")
  public String revisar(
      @PathVariable("id") long pedidoId,
      @RequestParam(name = "observacion", required = false) String observacion,
      RedirectAttributes redirect) {
    try {
      pedidos.revisarPedido(pedidoId, observacion);
      redirect.addFlashAttribute("mensaje", "El pedido " + pedidoId + " se revisó correctamente.");
      return "redirect:/supervision/pedidos?estado=REVISADO";
    } catch (RevisionRechazadaException | PedidosRemotoException e) {
      redirect.addFlashAttribute("errorRevision", e.getMessage());
    } catch (RuntimeException e) {
      log.error("Error inesperado al revisar el pedido {}.", pedidoId, e);
      redirect.addFlashAttribute("errorRevision", "Ocurrió un error interno al revisar el pedido.");
    }
    // PRG tambien ante error: el usuario no reenvia el POST al refrescar.
    return "redirect:/supervision/pedidos";
  }
}
