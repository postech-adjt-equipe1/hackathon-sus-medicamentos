package br.gov.sus.medicamentos.busca.infrastructure.telegram;

import br.gov.sus.medicamentos.busca.usecase.exception.AvisoNaoEnviadoException;

public class TelegramIndisponivelException extends AvisoNaoEnviadoException {
    public TelegramIndisponivelException(String motivoSemToken) {
        super("Telegram indisponível: " + motivoSemToken);
    }
}
