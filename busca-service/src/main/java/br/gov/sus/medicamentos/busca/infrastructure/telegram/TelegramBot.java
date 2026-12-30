package br.gov.sus.medicamentos.busca.infrastructure.telegram;

import br.gov.sus.medicamentos.busca.adapter.controller.BotController;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;

public class TelegramBot {

    private static final Logger log = LoggerFactory.getLogger(TelegramBot.class);
    private static final long PAUSA_APOS_FALHA_MS = 5000;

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
            for (var atualizacao : novasAtualizacoes()) {
                proximaAtualizacao = atualizacao.id() + 1;
                atender(atualizacao);
            }
        } catch (TelegramIndisponivelException e) {
            log.warn(e.getMessage());
            Thread.sleep(PAUSA_APOS_FALHA_MS);
        }
    }

    private List<Atualizacao> novasAtualizacoes() {
        return telegram.buscarAtualizacoes(proximaAtualizacao);
    }

    private void atender(Atualizacao atualizacao) {
        if (!atualizacao.ehTextoEmConversaPrivada()) return;
        var mensagem = atualizacao.mensagem();
        try {
            telegram.enviar(mensagem.chat().id(), responder(mensagem));
        } catch (TelegramIndisponivelException e) {
            log.warn("Resposta não enviada. {}", e.getMessage());
        }
    }

    private String responder(Atualizacao.Mensagem mensagem) {
        try {
            return controller.responder(mensagem.chat().id(), mensagem.texto()).texto();
        } catch (RuntimeException e) {
            log.error("Falha ao responder uma mensagem do bot", e);
            return "Tive um problema para responder. Tente de novo em alguns minutos.";
        }
    }
}
