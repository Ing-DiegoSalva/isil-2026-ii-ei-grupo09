package com.isil.edu.pe.pedidos.reportes.client;

import com.isil.edu.pe.pedidos.reportes.client.dto.PedidoRevisionDto;
import java.util.List;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Cliente HTTP (RestClient) hacia GET /api/v1/pedidos/revisiones de pedidos-service.
 * La URL base y los timeouts se configuran en application.properties.
 * Cualquier fallo (conexion, timeout, 4xx/5xx, sin instancias en Eureka) se informa como indisponibilidad.
 */
public class PedidosRestClient implements PedidosClient {

  private final RestClient restClient;

  public PedidosRestClient(RestClient restClient) {
    this.restClient = restClient;
  }

  @Override
  public List<PedidoRevisionDto> listarRevisiones(String estado) {
    try {
      List<PedidoRevisionDto> respuesta = restClient.get()
          .uri(uriBuilder -> {
            uriBuilder.path("/api/v1/pedidos/revisiones");
            if (estado != null) {
              uriBuilder.queryParam("estado", estado);
            }
            return uriBuilder.build();
          })
          .accept(MediaType.APPLICATION_JSON)
          .retrieve()
          .body(new ParameterizedTypeReference<List<PedidoRevisionDto>>() { });

      if (respuesta == null) {
        throw new PedidosNoDisponibleException("pedidos-service devolvió una respuesta vacía.", null);
      }
      return respuesta;
    } catch (RestClientException | IllegalStateException e) {
      throw new PedidosNoDisponibleException("pedidos-service no está disponible.", e);
    }
  }
}
