package br.gov.sus.medicamentos.busca.infrastructure.mensageria;

import br.gov.sus.medicamentos.events.ItemVoltouAoEstoque;
import br.gov.sus.medicamentos.busca.adapter.controller.AvisoController;
import org.springframework.amqp.rabbit.annotation.RabbitListener;

public class ItemVoltouListener {

    private final AvisoController controller;

    public ItemVoltouListener(AvisoController controller) {
        this.controller = controller;
    }

    @RabbitListener(queues = FilasDaBusca.ITEM_VOLTOU)
    void receber(ItemVoltouAoEstoque evento) {
        controller.itemVoltou(evento.codigoCnes(), evento.descricaoProduto(), evento.quantidade());
    }
}
