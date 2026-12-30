package br.gov.sus.medicamentos.ingestao.messaging;

import br.gov.sus.medicamentos.events.EstoqueAtualizado;
import br.gov.sus.medicamentos.events.EventosTopologia;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class EstoqueEventPublisher {
    private final RabbitTemplate rabbit;

    public EstoqueEventPublisher(RabbitTemplate rabbit) {
        this.rabbit = rabbit;
    }

    public void publicar(EstoqueAtualizado evento) {
        rabbit.convertAndSend(EventosTopologia.EXCHANGE, EventosTopologia.RK_ESTOQUE_ATUALIZADO, evento);
    }
}
