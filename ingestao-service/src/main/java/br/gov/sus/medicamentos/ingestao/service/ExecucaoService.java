package br.gov.sus.medicamentos.ingestao.service;

import io.micrometer.core.instrument.MeterRegistry;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/** Registra cada execução de coleta (sucesso/falha) para monitoramento. */
@Service
public class ExecucaoService {
    private final JdbcTemplate jdbc;
    private final MeterRegistry metrics;

    public ExecucaoService(JdbcTemplate jdbc, MeterRegistry metrics) {
        this.jdbc = jdbc;
        this.metrics = metrics;
    }

    public long iniciar(String tipo, Integer municipio) {
        return jdbc.queryForObject("""
                INSERT INTO ingestao_execucao (tipo, codigo_municipio, status) VALUES (?, ?, 'EXECUTANDO') RETURNING id
                """, Long.class, tipo, municipio);
    }

    public void sucesso(long id, String tipo, int registros, int eventos, String aviso) {
        jdbc.update("UPDATE ingestao_execucao SET status='SUCESSO', finalizado_em=now(), registros=?, eventos=?, erro=? WHERE id=?",
                registros, eventos, aviso, id);
        metrics.counter("ingestao.execucoes", "tipo", tipo, "status", "sucesso").increment();
    }

    public void falha(long id, String tipo, Throwable t) {
        String msg = t.getClass().getSimpleName() + ": " + t.getMessage();
        jdbc.update("UPDATE ingestao_execucao SET status='FALHA', finalizado_em=now(), erro=? WHERE id=?",
                msg.length() > 2000 ? msg.substring(0, 2000) : msg, id);
        metrics.counter("ingestao.execucoes", "tipo", tipo, "status", "falha").increment();
    }

    public Instant ultimoSucesso(String tipo) {
        var r = jdbc.queryForList("SELECT max(finalizado_em) FROM ingestao_execucao WHERE tipo=? AND status='SUCESSO'",
                java.sql.Timestamp.class, tipo);
        return r.isEmpty() || r.get(0) == null ? null : r.get(0).toInstant();
    }

    public boolean sucessoNoDia(String tipo, int municipio, java.time.LocalDate dia, java.time.ZoneId zona) {
        var ini = java.sql.Timestamp.from(dia.atStartOfDay(zona).toInstant());
        Integer n = jdbc.queryForObject(
                "SELECT count(*) FROM ingestao_execucao WHERE tipo=? AND codigo_municipio=? AND status='SUCESSO' AND finalizado_em >= ?",
                Integer.class, tipo, municipio, ini);
        return n != null && n > 0;
    }

    public Map<String, Object> ultima(String tipo) {
        var r = jdbc.queryForList("SELECT * FROM ingestao_execucao WHERE tipo=? ORDER BY iniciado_em DESC LIMIT 1", tipo);
        return r.isEmpty() ? null : r.get(0);
    }

    public List<Map<String, Object>> recentes(int limite) {
        return jdbc.queryForList("SELECT * FROM ingestao_execucao ORDER BY iniciado_em DESC LIMIT ?", limite);
    }

    /** Marca como falha execuções que ficaram EXECUTANDO por uma queda do processo. */
    public void encerrarOrfas() {
        jdbc.update("UPDATE ingestao_execucao SET status='FALHA', finalizado_em=now(), erro='Interrompida (processo reiniciado)' WHERE status='EXECUTANDO'");
    }
}
