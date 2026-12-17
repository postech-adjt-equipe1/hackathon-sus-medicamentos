package br.gov.sus.medicamentos.ingestao.web;

import br.gov.sus.medicamentos.ingestao.repository.IngestaoRepository;
import br.gov.sus.medicamentos.ingestao.service.ColetaDiariaJob;
import br.gov.sus.medicamentos.ingestao.service.ExecucaoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@Tag(name = "Ingestão", description = "Coleta dos dados abertos do governo e consultas à base ingerida")
public class IngestaoController {

    private final ColetaDiariaJob job;
    private final ExecucaoService execucoes;
    private final IngestaoRepository repo;
    private final Clock clock;

    public IngestaoController(ColetaDiariaJob job, ExecucaoService execucoes, IngestaoRepository repo, Clock clock) {
        this.job = job;
        this.execucoes = execucoes;
        this.repo = repo;
        this.clock = clock;
    }

    @Operation(summary = "Dispara a coleta manualmente (assíncrona)")
    @PostMapping("/ingestao/executar")
    public ResponseEntity<Map<String, String>> executar() {
        if (job.emAndamento()) return ResponseEntity.status(409).body(Map.of("status", "ja-em-andamento"));
        new Thread(job::executarTudo, "coleta-manual").start();
        return ResponseEntity.accepted().body(Map.of("status", "iniciada"));
    }

    @Operation(summary = "Últimas execuções da coleta (sucesso/falha, registros, eventos publicados)")
    @GetMapping("/ingestao/execucoes")
    public List<Map<String, Object>> execucoes(@RequestParam(defaultValue = "20") int limite) {
        return execucoes.recentes(Math.min(Math.max(limite, 1), 200));
    }

    @Operation(summary = "Lotes vencidos com saldo na última foto de cada unidade")
    @GetMapping("/estoque/lotes-vencidos")
    public List<Map<String, Object>> lotesVencidos(@RequestParam(required = false) Integer municipio) {
        return repo.lotesVencidos(municipio, LocalDate.now(clock));
    }

    @Operation(summary = "Preço de referência (mediana BPS) de um CATMAT numérico, ex.: 266863")
    @GetMapping("/precos/{catmatBase}")
    public ResponseEntity<Map<String, Object>> preco(@PathVariable String catmatBase) {
        var p = repo.resumoPreco(catmatBase);
        return p == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(p);
    }

    @Operation(summary = "Municípios da mesma região de saúde")
    @GetMapping("/regioes/{codigoMunicipio}")
    public List<Map<String, Object>> regiao(@PathVariable int codigoMunicipio) {
        return repo.regiaoDoMunicipio(codigoMunicipio);
    }
}
