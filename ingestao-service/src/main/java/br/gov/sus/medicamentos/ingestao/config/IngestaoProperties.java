package br.gov.sus.medicamentos.ingestao.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "ingestao")
public record IngestaoProperties(
        String apiBaseUrl,
        List<Integer> municipios,
        String cron,
        String zona,
        boolean executarAoIniciar,
        int alertaHorasSemColeta,
        int paginaEstoque,
        int paginaCnes,
        int paginaBps,
        int bpsMaxPaginas,
        int bpsMeses,
        int bpsValidadeDias,
        int timeoutSegundos) {}
