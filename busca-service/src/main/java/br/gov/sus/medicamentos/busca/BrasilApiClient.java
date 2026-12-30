package br.gov.sus.medicamentos.busca;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class BrasilApiClient {

    private final RestClient rest;

    public BrasilApiClient(@Value("${busca.brasil-api-url}") String url) {
        var factory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build());
        factory.setReadTimeout(Duration.ofSeconds(5));
        this.rest = RestClient.builder().baseUrl(url).requestFactory(factory).build();
    }

    public record Local(Integer municipio, Double latitude, Double longitude) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Resposta(Ibge ibge, Location location) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Ibge(Integer city) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Location(Coordenadas coordinates) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Coordenadas(Double latitude, Double longitude) {}

    @Retry(name = "brasilApi")
    @CircuitBreaker(name = "brasilApi")
    public Local localizar(String cep) {
        var r = rest.get().uri("/api/cep/v2/{cep}", cep).retrieve().body(Resposta.class);
        Integer municipio = r.ibge() == null || r.ibge().city() == null ? null : r.ibge().city() / 10;
        var c = r.location() == null ? null : r.location().coordinates();
        return c == null || c.latitude() == null || c.longitude() == null
                ? new Local(municipio, null, null)
                : new Local(municipio, c.latitude(), c.longitude());
    }
}
