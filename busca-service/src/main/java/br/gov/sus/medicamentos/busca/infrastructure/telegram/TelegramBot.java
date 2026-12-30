package br.gov.sus.medicamentos.busca.infrastructure.telegram;

import br.gov.sus.medicamentos.busca.adapter.controller.BotController;
import br.gov.sus.medicamentos.busca.adapter.presenter.RespostaDoBotDTO;
import br.gov.sus.medicamentos.busca.usecase.exception.PacienteInalcancavelException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;

public class TelegramBot {

    private static final Logger log = LoggerFactory.getLogger(TelegramBot.class);
    private static final long PAUSA_APOS_FALHA_MS = 5000;
    private static final RespostaDoBotDTO FALHA_INESPERADA = new RespostaDoBotDTO(
            "Tive um problema para responder. Tente de novo em alguns minutos.", null);

    private final TelegramClient telegram;
    private final BotController controller;
    private long proximaAtualizacao;

    public TelegramBot(TelegramClient telegram, BotController controller) {
        this.telegram = telegram;
        this.controller = controller;
    }

    @Scheduled(fixedDelay = 100)
    void atenderMensagens() throws InterruptedException {
        try {
            for (var atualizacao : telegram.buscarAtualizacoes(proximaAtualizacao)) {
                proximaAtualizacao = atualizacao.id() + 1;
                atender(atualizacao);
            }
        } catch (TelegramIndisponivelException e) {
            log.warn(e.getMessage());
            Thread.sleep(PAUSA_APOS_FALHA_MS);
        }
    }

    private void atender(Atualizacao atualizacao) {
        try {
            atualizacao.pedidoEmConversaPrivada()
                    .ifPresent(pedido -> telegram.enviar(pedido.chatId(), responder(pedido)));
            if (atualizacao.toque() != null) telegram.confirmarToque(atualizacao.toque().id());
        } catch (TelegramIndisponivelException | PacienteInalcancavelException e) {
            log.warn("Resposta não enviada. {}", e.getMessage());
        }
    }

    private RespostaDoBotDTO responder(Atualizacao.Pedido pedido) {
        try {
            return controller.responder(pedido.chatId(), pedido.texto());
        } catch (RuntimeException e) {
            log.error("Falha ao responder uma mensagem do bot", e);
            return FALHA_INESPERADA;
        }
    }
}
