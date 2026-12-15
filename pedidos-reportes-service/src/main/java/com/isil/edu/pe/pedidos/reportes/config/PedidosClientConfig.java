package com.isil.edu.pe.pedidos.reportes.config;

import com.isil.edu.pe.pedidos.reportes.client.PedidosClient;
import com.isil.edu.pe.pedidos.reportes.client.PedidosRestClient;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * RestClient balanceado: "http://pedidos-service" se resuelve por Eureka + LoadBalancer.
 * Para apuntar a una instancia fija (sin Eureka) no usar este bean: ver README.
 */
@Configuration
public class PedidosClientConfig {

  @Bean
  @LoadBalanced
  RestClient.Builder pedidosRestClientBuilder() {
    return RestClient.builder();
  }

  @Bean
  PedidosClient pedidosClient(
      RestClient.Builder pedidosRestClientBuilder,
      @Value("${pedidos.api.base-url}") String baseUrl,
      @Value("${pedidos.api.connect-timeout-ms:2000}") long connectTimeoutMs,
      @Value("${pedidos.api.read-timeout-ms:3000}") long readTimeoutMs) {

    SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
    factory.setConnectTimeout(Duration.ofMillis(connectTimeoutMs));
    factory.setReadTimeout(Duration.ofMillis(readTimeoutMs));

    RestClient restClient = pedidosRestClientBuilder
        .baseUrl(baseUrl)
        .requestFactory(factory)
        .build();
    return new PedidosRestClient(restClient);
  }
}
