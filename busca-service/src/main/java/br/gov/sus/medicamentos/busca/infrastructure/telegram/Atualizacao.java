package br.gov.sus.medicamentos.busca.infrastructure.telegram;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
record Atualizacao(@JsonProperty("update_id") long id, @JsonProperty("message") Mensagem mensagem) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Mensagem(Chat chat, @JsonProperty("text") String texto) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Chat(long id, @JsonProperty("type") String tipo) {}

    boolean ehTextoEmConversaPrivada() {
        return mensagem != null && mensagem.texto() != null && "private".equals(mensagem.chat().tipo());
    }
}
