package br.gov.sus.medicamentos.busca.infrastructure.telegram;

import br.gov.sus.medicamentos.busca.adapter.datasource.IMensageiroDataSource;
import br.gov.sus.medicamentos.busca.adapter.presenter.RespostaDoBotDTO;
import br.gov.sus.medicamentos.busca.usecase.exception.PacienteInalcancavelException;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

public class TelegramClient implements IMensageiroDataSource {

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
                        "allowed_updates", List.of("message", "callback_query")))
                .retrieve().body(Atualizacoes.class)).itens();
    }

    @Override
    public void enviar(long chatId, String texto) {
        enviarMensagem(Map.of("chat_id", chatId, "text", limitar(texto)));
    }

    void enviar(long chatId, RespostaDoBotDTO resposta) {
        if (resposta.botao() == null) {
            enviar(chatId, resposta.texto());
            return;
        }
        var botao = Map.of("text", resposta.botao().rotulo(), "callback_data", resposta.botao().comando());
        enviarMensagem(Map.of("chat_id", chatId, "text", limitar(resposta.texto()),
                "reply_markup", Map.of("inline_keyboard", List.of(List.of(botao)))));
    }

    void confirmarToque(String idDoToque) {
        semExporToken(() -> rest.post().uri("/answerCallbackQuery").body(Map.of("callback_query_id", idDoToque))
                .retrieve().toBodilessEntity());
    }

    private void enviarMensagem(Map<String, Object> mensagem) {
        semExporToken(() -> rest.post().uri("/sendMessage").body(mensagem).retrieve().toBodilessEntity());
    }

    private static String limitar(String texto) {
        return texto.length() <= TAMANHO_MAXIMO_DO_TEXTO ? texto : texto.substring(0, TAMANHO_MAXIMO_DO_TEXTO);
    }

    private static <T> T semExporToken(Supplier<T> chamada) {
        try {
            return chamada.get();
        } catch (HttpClientErrorException.Forbidden e) {
            throw new PacienteInalcancavelException();
        } catch (RestClientResponseException e) {
            throw new TelegramIndisponivelException("HTTP " + e.getStatusCode().value());
        } catch (RestClientException e) {
            throw new TelegramIndisponivelException(e.getClass().getSimpleName());
        }
    }
}
