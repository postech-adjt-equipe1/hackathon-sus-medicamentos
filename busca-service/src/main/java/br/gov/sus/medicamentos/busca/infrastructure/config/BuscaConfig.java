package br.gov.sus.medicamentos.busca.infrastructure.config;

import br.gov.sus.medicamentos.busca.adapter.controller.BuscaController;
import br.gov.sus.medicamentos.busca.adapter.datasource.ICepDataSource;
import br.gov.sus.medicamentos.busca.adapter.datasource.IEstoqueDataSource;
import java.time.Clock;
import java.time.ZoneId;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class BuscaConfig {

    @Bean
    Clock relogio() {
        return Clock.system(ZoneId.of("America/Sao_Paulo"));
    }

    @Bean
    BuscaController buscaController(IEstoqueDataSource estoque, ICepDataSource cep, Clock relogio) {
        return BuscaController.create(estoque, cep, relogio);
    }
}
