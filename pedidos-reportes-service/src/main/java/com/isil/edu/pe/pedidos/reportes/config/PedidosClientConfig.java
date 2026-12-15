package com.isil.edu.pe.pedidos.reportes.config;

import com.isil.edu.pe.pedidos.reportes.client.PedidosClient;
import com.isil.edu.pe.pedidos.reportes.client.PedidosRestClient;
import java.net.URI;
import java.time.Duration;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.http.client.support.HttpRequestWrapper;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * RestClient hacia pedidos-service. Si la URL base usa el nombre del servicio
 * (http://pedidos-service) se resuelve con el DiscoveryClient de Eureka en cada llamada.
 * Con una URL fija (PEDIDOS_URL=http://localhost:8085) se usa tal cual, sin Eureka.
 *
 * No se publica ningun bean RestClient.Builder: un builder global balanceado lo
 * tomaria tambien el cliente interno de Eureka y este no podria registrarse.
 */
@Configuration
public class PedidosClientConfig {

  @Bean
  PedidosClient pedidosClient(
      DiscoveryClient discoveryClient,
      @Value("${pedidos.api.base-url}") String baseUrl,
      @Value("${pedidos.api.service-id:pedidos-service}") String serviceId,
      @Value("${pedidos.api.connect-timeout-ms:2000}") long connectTimeoutMs,
      @Value("${pedidos.api.read-timeout-ms:3000}") long readTimeoutMs) {

    SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
    factory.setConnectTimeout(Duration.ofMillis(connectTimeoutMs));
    factory.setReadTimeout(Duration.ofMillis(readTimeoutMs));

    ClientHttpRequestInterceptor resolverPorEureka = (request, body, execution) -> {
      URI original = request.getURI();
      if (!serviceId.equals(original.getHost())) {
        return execution.execute(request, body);
      }
      List<ServiceInstance> instancias = discoveryClient.getInstances(serviceId);
      if (instancias.isEmpty()) {
        throw new IllegalStateException("No hay instancias registradas de " + serviceId);
      }
      ServiceInstance destino = instancias.getFirst();
      URI resuelta = UriComponentsBuilder.fromUri(original)
          .scheme(destino.isSecure() ? "https" : "http")
          .host(destino.getHost())
          .port(destino.getPort())
          .build(true)
          .toUri();
      return execution.execute(new HttpRequestWrapper(request) {
        @Override
        public URI getURI() {
          return resuelta;
        }
      }, body);
    };

    RestClient restClient = RestClient.builder()
        .baseUrl(baseUrl)
        .requestFactory(factory)
        .requestInterceptor(resolverPorEureka)
        .build();
    return new PedidosRestClient(restClient);
  }
}
