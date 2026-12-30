package br.gov.sus.medicamentos.ingestao.config;

import br.gov.sus.medicamentos.events.EventosTopologia;
import java.net.http.HttpClient;
import java.time.Clock;
import java.time.Duration;
import java.time.ZoneId;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class AppConfig {

    @Bean
    Clock clock(IngestaoProperties p) {
        return Clock.system(ZoneId.of(p.zona()));
    }

    @Bean
    RestClient govRestClient(IngestaoProperties p) {
        var http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        var factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofSeconds(p.timeoutSegundos()));
        return RestClient.builder().baseUrl(p.apiBaseUrl()).requestFactory(factory)
                .defaultHeader("Accept", "application/json").build();
    }

    @Bean
    TopicExchange estoqueExchange() {
        return new TopicExchange(EventosTopologia.EXCHANGE, true, false);
    }

    @Bean
    MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
