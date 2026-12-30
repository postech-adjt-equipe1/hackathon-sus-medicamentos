package br.gov.sus.medicamentos.busca.infrastructure.telegram;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Optional;

@JsonIgnoreProperties(ignoreUnknown = true)
record Atualizacao(@JsonProperty("update_id") long id, @JsonProperty("message") Mensagem mensagem,
                   @JsonProperty("callback_query") ToqueNoBotao toque) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Mensagem(Chat chat, @JsonProperty("text") String texto) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Chat(long id, @JsonProperty("type") String tipo) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record ToqueNoBotao(String id, @JsonProperty("data") String comando,
                        @JsonProperty("message") Mensagem mensagem) {}

    record Pedido(long chatId, String texto) {}

    Optional<Pedido> pedidoEmConversaPrivada() {
        return toque == null ? pedido(mensagem, mensagem == null ? null : mensagem.texto())
                : pedido(toque.mensagem(), toque.comando());
    }

    private static Optional<Pedido> pedido(Mensagem origem, String texto) {
        return origem == null || texto == null || !"private".equals(origem.chat().tipo())
                ? Optional.empty() : Optional.of(new Pedido(origem.chat().id(), texto));
    }
}
