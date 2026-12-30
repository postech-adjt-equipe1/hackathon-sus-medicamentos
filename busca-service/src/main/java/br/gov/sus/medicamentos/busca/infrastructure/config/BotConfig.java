package br.gov.sus.medicamentos.busca.infrastructure.config;

import br.gov.sus.medicamentos.busca.adapter.controller.BotController;
import br.gov.sus.medicamentos.busca.adapter.datasource.ICepDataSource;
import br.gov.sus.medicamentos.busca.adapter.datasource.IConversaDataSource;
import br.gov.sus.medicamentos.busca.adapter.datasource.IEstoqueDataSource;
import br.gov.sus.medicamentos.busca.infrastructure.telegram.TelegramBot;
import br.gov.sus.medicamentos.busca.infrastructure.telegram.TelegramClient;
import java.time.Clock;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
@ConditionalOnExpression("!'${busca.telegram.token}'.isBlank()")
public class BotConfig {

    @Bean
    TelegramClient telegramClient(@Value("${busca.telegram.url}") String url,
                                  @Value("${busca.telegram.token}") String token) {
        return new TelegramClient(url, token);
    }

    @Bean
    BotController botController(IEstoqueDataSource estoque, ICepDataSource cep, IConversaDataSource conversas,
                                Clock relogio) {
        return BotController.create(estoque, cep, conversas, relogio);
    }

    @Bean
    TelegramBot telegramBot(TelegramClient telegram, BotController controller) {
        return new TelegramBot(telegram, controller);
    }
}
