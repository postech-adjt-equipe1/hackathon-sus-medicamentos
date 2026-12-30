package br.gov.sus.medicamentos.ingestao.web;

import br.gov.sus.medicamentos.ingestao.config.IngestaoProperties;
import br.gov.sus.medicamentos.ingestao.service.ExecucaoService;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

/** Monitoramento: DOWN se a última coleta falhou e já faz tempo demais que não há uma com sucesso. */
@Component("coleta")
public class ColetaHealthIndicator implements HealthIndicator {
    private final ExecucaoService execucoes;
    private final IngestaoProperties props;
    private final Clock clock;

    public ColetaHealthIndicator(ExecucaoService execucoes, IngestaoProperties props, Clock clock) {
        this.execucoes = execucoes;
        this.props = props;
        this.clock = clock;
    }

    @Override
    public Health health() {
        Instant ok = execucoes.ultimoSucesso("ESTOQUE");
        var ultima = execucoes.ultima("ESTOQUE");
        Health.Builder b;
        if (ok == null) {
            b = ultima != null && "FALHA".equals(ultima.get("status")) ? Health.down() : Health.unknown();
        } else {
            long horas = Duration.between(ok, clock.instant()).toHours();
            b = horas > props.alertaHorasSemColeta() ? Health.down() : Health.up();
            b.withDetail("horasDesdeUltimoSucesso", horas);
        }
        if (ultima != null) {
            b.withDetail("ultimaExecucaoStatus", ultima.get("status"));
            if (ultima.get("erro") != null) b.withDetail("ultimoErro", ultima.get("erro"));
        }
        return b.withDetail("ultimoSucesso", ok == null ? "nunca" : ok.toString()).build();
    }
}
