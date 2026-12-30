package br.gov.sus.medicamentos.busca.infrastructure.telegram;

public class TelegramIndisponivelException extends RuntimeException {
    public TelegramIndisponivelException(String motivoSemToken) {
        super("Telegram indisponível: " + motivoSemToken);
    }
}
