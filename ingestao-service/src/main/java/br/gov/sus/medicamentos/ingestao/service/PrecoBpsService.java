package br.gov.sus.medicamentos.ingestao.service;

import br.gov.sus.medicamentos.ingestao.client.GovApiClient;
import br.gov.sus.medicamentos.ingestao.client.GovApiClient.CompraBps;
import br.gov.sus.medicamentos.ingestao.config.IngestaoProperties;
import br.gov.sus.medicamentos.ingestao.domain.Estatistica;
import br.gov.sus.medicamentos.ingestao.repository.IngestaoRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** Preço de referência por CATMAT: mediana das compras públicas recentes do Banco de Preços em Saúde. */
@Service
public class PrecoBpsService {
    private static final Logger log = LoggerFactory.getLogger(PrecoBpsService.class);

    private final GovApiClient api;
    private final IngestaoRepository repo;
    private final ExecucaoService execucoes;
    private final IngestaoProperties props;
    private final Clock clock;

    public PrecoBpsService(GovApiClient api, IngestaoRepository repo, ExecucaoService execucoes,
                           IngestaoProperties props, Clock clock) {
        this.api = api;
        this.repo = repo;
        this.execucoes = execucoes;
        this.props = props;
        this.clock = clock;
    }

    /** Atualiza o preço dos itens em estoque que estão sem preço ou com preço velho. */
    public int atualizarPrecos() {
        long id = execucoes.iniciar("PRECOS", null);
        try {
            List<String> bases = repo.catmatsSemPrecoRecente(props.bpsValidadeDias());
            int ok = 0, semDado = 0, erros = 0;
            for (String base : bases) {
                try {
                    if (atualizar(base)) ok++; else semDado++;
                } catch (RuntimeException e) {
                    erros++;
                    log.warn("Preço BPS do CATMAT {} falhou: {}", base, e.toString());
                    if (erros >= 5 && ok == 0) throw e; // API fora do ar: desiste cedo
                }
            }
            String aviso = (semDado + erros) == 0 ? null : semDado + " itens sem compras no período, " + erros + " erros";
            execucoes.sucesso(id, "PRECOS", ok, 0, aviso);
            log.info("Preços BPS: {} atualizados, {} sem dado, {} erros", ok, semDado, erros);
            return ok;
        } catch (RuntimeException e) {
            execucoes.falha(id, "PRECOS", e);
            throw e;
        }
    }

    boolean atualizar(String catmatBase) {
        LocalDate fim = LocalDate.now(clock);
        LocalDate ini = fim.minusMonths(props.bpsMeses());
        List<Double> precos = new ArrayList<>();
        for (int pagina = 1; pagina <= props.bpsMaxPaginas(); pagina++) {
            List<CompraBps> compras = api.comprasBps(catmatBase, ini, pagina, props.paginaBps());
            compras.stream().map(CompraBps::precoUnitario).filter(p -> p != null && p > 0).forEach(precos::add);
            if (compras.size() < props.paginaBps()) break;
        }
        if (precos.isEmpty()) return false;
        repo.salvarPreco(catmatBase, Estatistica.mediana(precos), precos.size(), ini, fim);
        return true;
    }
}
