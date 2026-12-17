package br.gov.sus.medicamentos.ingestao;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import br.gov.sus.medicamentos.events.EstoqueAtualizado;
import br.gov.sus.medicamentos.ingestao.messaging.EstoqueEventPublisher;
import br.gov.sus.medicamentos.ingestao.service.IngestaoEstoqueService;
import br.gov.sus.medicamentos.ingestao.service.PrecoBpsService;
import br.gov.sus.medicamentos.ingestao.service.RegiaoSaudeService;
import java.io.IOException;
import java.time.*;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.*;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers
@SpringBootTest(properties = {
        "ingestao.agendamento-ativo=false",
        "resilience4j.retry.instances.govApi.wait-duration=10ms",
        "resilience4j.retry.instances.govApi.enable-exponential-backoff=false",
        "spring.rabbitmq.listener.simple.auto-startup=false"})
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class IngestaoIntegracaoTest {

    @Container
    static PostgreSQLContainer<?> pg = new PostgreSQLContainer<>("postgres:16");
    static FakeGovApi gov;
    static final MutableClock relogio = new MutableClock(LocalDate.of(2026, 12, 10));

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) throws IOException {
        gov = new FakeGovApi();
        r.add("spring.datasource.url", pg::getJdbcUrl);
        r.add("spring.datasource.username", pg::getUsername);
        r.add("spring.datasource.password", pg::getPassword);
        r.add("ingestao.api-base-url", gov::url);
    }

    @AfterAll
    static void fim() { gov.close(); }

    @TestConfiguration
    static class Cfg {
        @Bean @Primary Clock clockDeTeste() { return relogio; }
    }

    @MockBean EstoqueEventPublisher publisher;
    @Autowired IngestaoEstoqueService estoque;
    @Autowired PrecoBpsService precos;
    @Autowired RegiaoSaudeService regioes;
    @Autowired JdbcTemplate jdbc;

    @Test @Order(1)
    void primeiraColetaSobreviveA503GravaFotoEPublicaEventos() {
        gov.estoqueJson = "{\"parametros\":[" + String.join(",",
                FakeGovApi.item("BR0266863U0062INAT", "METRONIDAZOL 40 MG/ML SUSPENSÃO ORAL", 100, "L1", "2026-12-01"),
                FakeGovApi.item("BR0266863U0062INAT", "METRONIDAZOL 40 MG/ML SUSPENSÃO ORAL", 50, "L2", "2027-06-30"),
                FakeGovApi.item("BR0267140U0042", "AZITROMICINA 500 MG COMPRIMIDO", 10, "A1", "2027-01-31")) + "]}";
        gov.falhasRestantes = 2; // 2 respostas 503 antes de funcionar

        var r = estoque.coletar(411850);

        assertEquals(3, r.linhas());
        assertEquals(2, r.eventos());
        assertEquals(4, gov.chamadasEstoque.get(), "2 respostas 503 + página de dados + página vazia");
        assertEquals(3, jdbc.queryForObject("SELECT count(*) FROM estoque_snapshot", Integer.class));
        assertEquals("266863", jdbc.queryForObject("SELECT catmat_base FROM medicamento WHERE codigo_catmat='BR0266863U0062INAT'", String.class));
        assertEquals(-26.2466708, jdbc.queryForObject("SELECT latitude FROM estabelecimento WHERE codigo_cnes=17841", Double.class), 1e-6);

        var cap = ArgumentCaptor.forClass(EstoqueAtualizado.class);
        verify(publisher, times(2)).publicar(cap.capture());
        var metro = cap.getAllValues().stream().filter(e -> e.codigoCatmat().startsWith("BR0266863")).findFirst().orElseThrow();
        assertEquals(150.0, metro.quantidadeTotal());
        assertNull(metro.quantidadeAnterior());
        assertTrue(metro.lotes().stream().anyMatch(l -> l.numeroLote().equals("L1") && l.vencido()), "L1 venceu em 01/12");
        assertTrue(metro.lotes().stream().anyMatch(l -> l.numeroLote().equals("L2") && !l.vencido()));
    }

    @Test @Order(2)
    void rodarDeNovoNoMesmoDiaEhIdempotenteESemEventos() {
        reset(publisher);
        estoque.coletar(411850);
        assertEquals(3, jdbc.queryForObject("SELECT count(*) FROM estoque_snapshot", Integer.class));
        verify(publisher, never()).publicar(any());
    }

    @Test @Order(3)
    void diaSeguintePublicaSoOQueMudouEZeradoViraQuantidadeZero() {
        relogio.avancarUmDia();
        gov.estoqueJson = "{\"parametros\":[" + String.join(",",
                FakeGovApi.item("BR0266863U0062INAT", "METRONIDAZOL 40 MG/ML SUSPENSÃO ORAL", 100, "L1", "2026-12-01"),
                FakeGovApi.item("BR0266863U0062INAT", "METRONIDAZOL 40 MG/ML SUSPENSÃO ORAL", 50, "L2", "2027-06-30")) + "]}";
        reset(publisher);
        estoque.coletar(411850);

        var cap = ArgumentCaptor.forClass(EstoqueAtualizado.class);
        verify(publisher, times(1)).publicar(cap.capture());
        var azi = cap.getValue();
        assertTrue(azi.codigoCatmat().startsWith("BR0267140"));
        assertEquals(0.0, azi.quantidadeTotal());
        assertEquals(10.0, azi.quantidadeAnterior());
        assertEquals(2, jdbc.queryForObject("SELECT count(DISTINCT data_coleta) FROM estoque_snapshot", Integer.class));
    }

    @Test @Order(4)
    void apiForaDoArNaoApagaHistoricoERegistraFalha() {
        gov.falhasRestantes = 100;
        long antes = jdbc.queryForObject("SELECT count(*) FROM estoque_snapshot", Long.class);
        assertThrows(RuntimeException.class, () -> estoque.coletar(411850));
        gov.falhasRestantes = 0;
        assertEquals(antes, jdbc.queryForObject("SELECT count(*) FROM estoque_snapshot", Long.class));
        assertEquals("FALHA", jdbc.queryForObject("SELECT status FROM ingestao_execucao ORDER BY id DESC LIMIT 1", String.class));
    }

    @Test @Order(5)
    void precoBpsEhMedianaEMedicamentoDeBuscaTolerante() {
        assertEquals(1, precos.atualizarPrecos()); // só o metronidazol está na última foto
        // mediana de 5, 7 e 900 = 7 (robusta a outlier)
        assertEquals(7.0, jdbc.queryForObject("SELECT mediana FROM preco_bps WHERE catmat_base='266863'", Double.class), 1e-9);
        // pg_trgm (word_similarity): erro de digitação ainda encontra
        var achados = jdbc.queryForList("SELECT codigo_catmat FROM medicamento WHERE 'metronidazl' <% descricao_normalizada", String.class);
        assertFalse(achados.isEmpty());
    }

    @Test @Order(6)
    void regioesDeSaudeCarregadas() {
        assertEquals(2, regioes.carregar());
        List<Map<String, Object>> vizinhos = jdbc.queryForList(
                "SELECT r2.codigo_municipio FROM regiao_saude r1 JOIN regiao_saude r2 USING (codigo_regiao) WHERE r1.codigo_municipio=411850");
        assertEquals(2, vizinhos.size());
        assertEquals("PATO BRANCO", jdbc.queryForObject("SELECT municipio FROM regiao_saude WHERE codigo_municipio=411850", String.class));
    }

    static class MutableClock extends Clock {
        private Instant now;
        MutableClock(LocalDate d) { now = d.atTime(10, 0).atZone(ZoneId.of("America/Sao_Paulo")).toInstant(); }
        void avancarUmDia() { now = now.plus(Duration.ofDays(1)); }
        @Override public ZoneId getZone() { return ZoneId.of("America/Sao_Paulo"); }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return now; }
    }
}
