package br.gov.sus.medicamentos.ingestao.service;

import br.gov.sus.medicamentos.events.EstoqueAtualizado;
import br.gov.sus.medicamentos.ingestao.client.GovApiClient;
import br.gov.sus.medicamentos.ingestao.client.GovApiClient.Estabelecimento;
import br.gov.sus.medicamentos.ingestao.client.GovApiClient.EstoqueItem;
import br.gov.sus.medicamentos.ingestao.config.IngestaoProperties;
import br.gov.sus.medicamentos.ingestao.domain.Catmat;
import br.gov.sus.medicamentos.ingestao.messaging.EstoqueEventPublisher;
import br.gov.sus.medicamentos.ingestao.repository.IngestaoRepository;
import br.gov.sus.medicamentos.ingestao.repository.IngestaoRepository.*;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Coleta diária: baixa CNES e estoque de um município, grava a "foto do dia" numa transação
 * (falha da API não deixa dado parcial) e publica {@link EstoqueAtualizado} para o que mudou.
 */
@Service
public class IngestaoEstoqueService {
    private static final Logger log = LoggerFactory.getLogger(IngestaoEstoqueService.class);

    public record Resultado(int municipio, int linhas, int eventos, String aviso) {}

    private final GovApiClient api;
    private final IngestaoRepository repo;
    private final EstoqueEventPublisher publisher;
    private final ExecucaoService execucoes;
    private final IngestaoProperties props;
    private final TransactionTemplate tx;
    private final Clock clock;

    public IngestaoEstoqueService(GovApiClient api, IngestaoRepository repo, EstoqueEventPublisher publisher,
                                  ExecucaoService execucoes, IngestaoProperties props, TransactionTemplate tx,
                                  Clock clock) {
        this.api = api;
        this.repo = repo;
        this.publisher = publisher;
        this.execucoes = execucoes;
        this.props = props;
        this.tx = tx;
        this.clock = clock;
    }

    public Resultado coletar(int municipio) {
        long execId = execucoes.iniciar("ESTOQUE", municipio);
        try {
            Resultado r = executar(municipio);
            execucoes.sucesso(execId, "ESTOQUE", r.linhas(), r.eventos(), r.aviso());
            return r;
        } catch (RuntimeException e) {
            log.error("Coleta de estoque do município {} falhou", municipio, e);
            execucoes.falha(execId, "ESTOQUE", e);
            throw e;
        }
    }

    Resultado executar(int municipio) {
        LocalDate hoje = LocalDate.now(clock);

        // 1) baixa tudo antes de gravar: falha na API não deixa coleta pela metade
        List<Estabelecimento> cnes = baixarCnes(municipio);
        List<EstoqueItem> estoque = baixarEstoque(municipio);
        log.info("Município {}: {} estabelecimentos CNES, {} linhas de estoque baixadas", municipio, cnes.size(), estoque.size());
        if (estoque.isEmpty()) {
            throw new IllegalStateException("API retornou estoque vazio para o município " + municipio
                    + " (possível indisponibilidade); coleta descartada para não apagar o histórico");
        }

        // 2) grava a foto do dia numa única transação (guardando antes o estado anterior para comparar)
        var anteriores = repo.totaisAnteriores(hoje, municipio);
        tx.executeWithoutResult(s -> {
            repo.limparColeta(hoje, municipio);
            gravar(hoje, cnes, estoque);
        });

        // 3) eventos para o que mudou em relação ao estado anterior
        List<EstoqueAtualizado> eventos = calcularEventos(hoje, municipio, anteriores);
        int publicados = 0;
        String aviso = null;
        try {
            for (var e : eventos) {
                publisher.publicar(e);
                publicados++;
            }
        } catch (RuntimeException e) {
            aviso = "Coleta gravada, mas a publicação de eventos falhou após " + publicados + "/" + eventos.size()
                    + ": " + e.getMessage();
            log.error(aviso, e);
        }
        return new Resultado(municipio, estoque.size(), publicados, aviso);
    }

    private List<Estabelecimento> baixarCnes(int municipio) {
        List<Estabelecimento> todos = new ArrayList<>();
        for (int off = 0; ; ) {
            var pag = api.estabelecimentos(municipio, off, props.paginaCnes());
            if (pag.isEmpty()) break;
            todos.addAll(pag);
            off += pag.size();
        }
        return todos;
    }

    private List<EstoqueItem> baixarEstoque(int municipio) {
        List<EstoqueItem> todos = new ArrayList<>();
        for (int off = 0; ; ) {
            var pag = api.estoque(municipio, off, props.paginaEstoque());
            if (pag.isEmpty()) break;
            todos.addAll(pag);
            off += pag.size();
        }
        return todos;
    }

    void gravar(LocalDate hoje, List<Estabelecimento> cnes, List<EstoqueItem> estoque) {
        repo.upsertEstabelecimentoCnes(cnes.stream().filter(e -> e.codigoCnes() != null && e.codigoMunicipio() != null).toList());

        Map<Long, Fac> facs = new LinkedHashMap<>();
        Map<String, Med> meds = new LinkedHashMap<>();
        Map<String, LinhaSnapshot> linhas = new LinkedHashMap<>();
        for (EstoqueItem i : estoque) {
            if (i.codigoCnes() == null || i.codigoCatmat() == null || i.quantidade() == null || i.codigoMunicipio() == null) continue;
            String nome = i.nomeFantasia() != null && !i.nomeFantasia().isBlank() ? i.nomeFantasia() : i.razaoSocial();
            facs.put(i.codigoCnes(), new Fac(i.codigoCnes(), nome == null ? "CNES " + i.codigoCnes() : nome, i.razaoSocial(),
                    i.codigoUf(), i.codigoMunicipio(), i.municipio(), i.uf(), i.cep(), i.logradouro(),
                    i.numeroEndereco(), i.bairro(), i.telefone(), i.email(), i.latitude(), i.longitude()));
            String desc = i.descricaoProduto() == null ? i.codigoCatmat() : i.descricaoProduto().trim();
            meds.put(i.codigoCatmat(), new Med(i.codigoCatmat(), Catmat.base(i.codigoCatmat()),
                    desc, Catmat.normalizar(desc)));
            String lote = i.numeroLote() == null ? "" : i.numeroLote().trim();
            String chave = i.codigoCnes() + "|" + i.codigoCatmat() + "|" + lote;
            LocalDate validade = data(i.dataValidade());
            // linhas duplicadas na fonte (mesmo lote) somam
            linhas.merge(chave, new LinhaSnapshot(i.codigoCnes(), i.codigoCatmat(), lote, i.quantidade(), validade,
                            data(i.dataPosicaoEstoque()), i.siglaPrograma(), i.sistemaOrigem()),
                    (a, b) -> new LinhaSnapshot(a.cnes(), a.catmat(), a.lote(), a.quantidade() + b.quantidade(), a.validade(),
                            a.dataPosicao(), a.programa(), a.sistema()));
        }
        // estabelecimentos já vindos do CNES têm prioridade para nome; estoque completa coordenadas/endereço
        repo.upsertEstabelecimentos(new ArrayList<>(facs.values()));
        repo.upsertMedicamentos(new ArrayList<>(meds.values()));
        repo.upsertSnapshot(hoje, new ArrayList<>(linhas.values()));
    }

    List<EstoqueAtualizado> calcularEventos(LocalDate hoje, int municipio, Map<ItemKey, Double> anteriores) {
        var atuais = repo.totaisDaColeta(hoje, municipio);
        var lotes = repo.lotesDaColeta(hoje, municipio);

        Set<ItemKey> mudou = new LinkedHashSet<>();
        atuais.forEach((k, v) -> {
            Double ant = anteriores.get(k);
            if (ant == null || Math.abs(ant - v) > 1e-9) mudou.add(k);
        });
        anteriores.forEach((k, v) -> {
            if (!atuais.containsKey(k) && v > 0) mudou.add(k); // sumiu da fonte: saldo zerado
        });

        var desc = repo.descricoes(mudou.stream().map(ItemKey::catmat).distinct().toList());
        Instant agora = clock.instant();
        List<EstoqueAtualizado> out = new ArrayList<>();
        for (ItemKey k : mudou) {
            out.add(new EstoqueAtualizado(UUID.randomUUID(), agora, hoje, k.cnes(), municipio, k.catmat(),
                    desc.get(k.catmat()), atuais.getOrDefault(k, 0.0), anteriores.get(k),
                    lotes.getOrDefault(k, List.of())));
        }
        return out;
    }

    static LocalDate data(String s) {
        if (s == null || s.length() < 10) return null;
        try {
            return LocalDate.parse(s.substring(0, 10));
        } catch (RuntimeException e) {
            return null;
        }
    }
}
