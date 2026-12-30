package br.gov.sus.medicamentos.busca.infrastructure.telegram;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

public class TelegramClient {

    private static final int ESPERA_POR_MENSAGENS_SEGUNDOS = 25;
    private static final int TAMANHO_MAXIMO_DO_TEXTO = 4096;

    private final RestClient rest;

    public TelegramClient(String url, String token) {
        var factory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build());
        factory.setReadTimeout(Duration.ofSeconds(ESPERA_POR_MENSAGENS_SEGUNDOS + 10));
        this.rest = RestClient.builder().baseUrl(url + "/bot" + token).requestFactory(factory).build();
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Atualizacoes(@JsonProperty("result") List<Atualizacao> itens) {}

    List<Atualizacao> buscarAtualizacoes(long aPartirDe) {
        return semExporToken(() -> rest.post().uri("/getUpdates")
                .body(Map.of("offset", aPartirDe, "timeout", ESPERA_POR_MENSAGENS_SEGUNDOS,
                        "allowed_updates", List.of("message")))
                .retrieve().body(Atualizacoes.class)).itens();
    }

    void enviar(long chatId, String texto) {
        semExporToken(() -> rest.post().uri("/sendMessage")
                .body(Map.of("chat_id", chatId, "text", limitar(texto))).retrieve().toBodilessEntity());
    }

    private static String limitar(String texto) {
        return texto.length() <= TAMANHO_MAXIMO_DO_TEXTO ? texto : texto.substring(0, TAMANHO_MAXIMO_DO_TEXTO);
    }

    private static <T> T semExporToken(Supplier<T> chamada) {
        try {
            return chamada.get();
        } catch (RestClientResponseException e) {
            throw new TelegramIndisponivelException("HTTP " + e.getStatusCode().value());
        } catch (RestClientException e) {
            throw new TelegramIndisponivelException(e.getClass().getSimpleName());
        }
    }
}
