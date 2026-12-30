package br.gov.sus.medicamentos.busca.infrastructure.config;

import br.gov.sus.medicamentos.events.EventosTopologia;
import br.gov.sus.medicamentos.busca.adapter.controller.AvisoController;
import br.gov.sus.medicamentos.busca.adapter.datasource.IEstoqueDataSource;
import br.gov.sus.medicamentos.busca.adapter.datasource.IInscricaoDataSource;
import br.gov.sus.medicamentos.busca.adapter.datasource.IMensageiroDataSource;
import br.gov.sus.medicamentos.busca.infrastructure.mensageria.FilasDaBusca;
import br.gov.sus.medicamentos.busca.infrastructure.mensageria.ItemVoltouListener;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ComBotLigado
public class AvisoConfig {

    @Bean
    AvisoController avisoController(IInscricaoDataSource inscricoes, IEstoqueDataSource estoque,
                                    IMensageiroDataSource mensageiro) {
        return AvisoController.create(inscricoes, estoque, mensageiro);
    }

    @Bean
    ItemVoltouListener itemVoltouListener(AvisoController controller) {
        return new ItemVoltouListener(controller);
    }

    @Bean
    TopicExchange estoqueExchange() {
        return new TopicExchange(EventosTopologia.EXCHANGE, true, false);
    }

    @Bean
    Queue filaItemVoltou() {
        return QueueBuilder.durable(FilasDaBusca.ITEM_VOLTOU)
                .deadLetterExchange("").deadLetterRoutingKey(FilasDaBusca.ITEM_VOLTOU_COM_FALHA).build();
    }

    @Bean
    Queue filaItemVoltouComFalha() {
        return QueueBuilder.durable(FilasDaBusca.ITEM_VOLTOU_COM_FALHA).build();
    }

    @Bean
    Binding ligacaoItemVoltou(Queue filaItemVoltou, TopicExchange estoqueExchange) {
        return BindingBuilder.bind(filaItemVoltou).to(estoqueExchange).with(EventosTopologia.RK_ITEM_VOLTOU);
    }

    @Bean
    MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
