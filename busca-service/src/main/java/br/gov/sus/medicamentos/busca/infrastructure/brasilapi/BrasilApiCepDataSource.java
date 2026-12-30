package br.gov.sus.medicamentos.busca.infrastructure.brasilapi;

import br.gov.sus.medicamentos.busca.adapter.datasource.EnderecoDoCepDTO;
import br.gov.sus.medicamentos.busca.adapter.datasource.ICepDataSource;
import br.gov.sus.medicamentos.busca.infrastructure.config.CacheConfig;
import br.gov.sus.medicamentos.busca.usecase.exception.ConsultaDeCepIndisponivelException;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class BrasilApiCepDataSource implements ICepDataSource {

    private static final Logger log = LoggerFactory.getLogger(BrasilApiCepDataSource.class);

    private final RestClient rest;

    public BrasilApiCepDataSource(@Value("${busca.brasil-api-url}") String url) {
        var factory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build());
        factory.setReadTimeout(Duration.ofSeconds(5));
        this.rest = RestClient.builder().baseUrl(url).requestFactory(factory).build();
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Resposta(Ibge ibge, Location location) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Ibge(Integer city) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Location(Coordenadas coordinates) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Coordenadas(Double latitude, Double longitude) {}

    @Override
    @Cacheable(CacheConfig.ENDERECOS)
    @Retry(name = "brasilApi", fallbackMethod = "indisponivel")
    @CircuitBreaker(name = "brasilApi")
    public Optional<EnderecoDoCepDTO> buscar(String cep) {
        try {
            return Optional.ofNullable(rest.get().uri("/api/cep/v2/{cep}", cep).retrieve().body(Resposta.class))
                    .map(BrasilApiCepDataSource::paraDTO);
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        }
    }

    private static EnderecoDoCepDTO paraDTO(Resposta r) {
        var c = r.location() == null ? null : r.location().coordinates();
        return new EnderecoDoCepDTO(r.ibge() == null ? null : r.ibge().city(),
                c == null ? null : c.latitude(), c == null ? null : c.longitude());
    }

    @SuppressWarnings("unused")
    private Optional<EnderecoDoCepDTO> indisponivel(String cep, RestClientException e) {
        return falhar(e);
    }

    @SuppressWarnings("unused")
    private Optional<EnderecoDoCepDTO> indisponivel(String cep, CallNotPermittedException e) {
        return falhar(e);
    }

    private static Optional<EnderecoDoCepDTO> falhar(RuntimeException e) {
        log.warn("BrasilAPI indisponível: {}", e.getClass().getSimpleName());
        throw new ConsultaDeCepIndisponivelException(e);
    }
}
