package br.gov.sus.medicamentos.ingestao.service;

import br.gov.sus.medicamentos.ingestao.client.GovApiClient;
import br.gov.sus.medicamentos.ingestao.repository.IngestaoRepository;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

/** Carrega a tabela município → região de saúde → macrorregião (base do remanejamento regional). */
@Service
public class RegiaoSaudeService {
    private static final int PAGINA = 1000;
    private final GovApiClient api;
    private final IngestaoRepository repo;
    private final ExecucaoService execucoes;

    public RegiaoSaudeService(GovApiClient api, IngestaoRepository repo, ExecucaoService execucoes) {
        this.api = api;
        this.repo = repo;
        this.execucoes = execucoes;
    }

    public int carregar() {
        long id = execucoes.iniciar("REGIOES", null);
        try {
            List<GovApiClient.MunicipioRegiao> todos = new ArrayList<>();
            // a API limita o tamanho real da página (860) abaixo do limit pedido: avança pelo tamanho recebido
            for (int off = 0; ; ) {
                var pag = api.regioes(off, PAGINA);
                if (pag.isEmpty()) break;
                todos.addAll(pag);
                off += pag.size();
            }
            todos.removeIf(r -> r.codigoMunicipio() == null || r.codigoRegiao() == null);
            repo.upsertRegioes(todos);
            execucoes.sucesso(id, "REGIOES", todos.size(), 0, null);
            return todos.size();
        } catch (RuntimeException e) {
            execucoes.falha(id, "REGIOES", e);
            throw e;
        }
    }

    public boolean carregada() {
        return repo.totalRegioes() > 0;
    }
}
