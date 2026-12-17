package br.gov.sus.medicamentos.ingestao.service;

import br.gov.sus.medicamentos.ingestao.config.IngestaoProperties;
import java.time.Clock;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Dispara a coleta todo dia (cron) e, ao subir, recupera uma coleta perdida do dia. */
@Component
public class ColetaDiariaJob {
    private static final Logger log = LoggerFactory.getLogger(ColetaDiariaJob.class);

    private final IngestaoProperties props;
    private final IngestaoEstoqueService estoque;
    private final PrecoBpsService precos;
    private final RegiaoSaudeService regioes;
    private final ExecucaoService execucoes;
    private final Clock clock;
    private final boolean agendamentoAtivo;
    private final AtomicBoolean rodando = new AtomicBoolean();

    public ColetaDiariaJob(IngestaoProperties props, IngestaoEstoqueService estoque, PrecoBpsService precos,
                           RegiaoSaudeService regioes, ExecucaoService execucoes, Clock clock,
                           @Value("${ingestao.agendamento-ativo:true}") boolean agendamentoAtivo) {
        this.props = props;
        this.estoque = estoque;
        this.precos = precos;
        this.regioes = regioes;
        this.execucoes = execucoes;
        this.clock = clock;
        this.agendamentoAtivo = agendamentoAtivo;
    }

    @Scheduled(cron = "${ingestao.cron}", zone = "${ingestao.zona}")
    public void diario() {
        if (agendamentoAtivo) executarTudo();
    }

    @EventListener(ApplicationReadyEvent.class)
    public void aoIniciar() {
        if (!agendamentoAtivo) return;
        execucoes.encerrarOrfas();
        if (!props.executarAoIniciar()) return;
        boolean feito = props.municipios().stream()
                .allMatch(m -> execucoes.sucessoNoDia("ESTOQUE", m, LocalDate.now(clock), clock.getZone()));
        if (!feito) new Thread(this::executarTudo, "coleta-inicial").start();
    }

    /** Executa regiões (1ª vez), estoque de cada município e preços. Um passo falho não impede os demais. */
    public void executarTudo() {
        if (!rodando.compareAndSet(false, true)) {
            log.warn("Coleta já em andamento; ignorando novo disparo");
            return;
        }
        try {
            if (!regioes.carregada()) {
                try { regioes.carregar(); } catch (RuntimeException e) { log.error("Falha ao carregar regiões", e); }
            }
            for (int m : props.municipios()) {
                try { estoque.coletar(m); } catch (RuntimeException e) { /* já registrado em ingestao_execucao */ }
            }
            try { precos.atualizarPrecos(); } catch (RuntimeException e) { log.error("Falha na atualização de preços", e); }
        } finally {
            rodando.set(false);
        }
    }

    public boolean emAndamento() {
        return rodando.get();
    }
}
