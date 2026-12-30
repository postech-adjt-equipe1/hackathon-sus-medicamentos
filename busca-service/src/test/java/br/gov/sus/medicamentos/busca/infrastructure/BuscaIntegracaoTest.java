package br.gov.sus.medicamentos.busca.infrastructure;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers
@AutoConfigureMockMvc
@SpringBootTest(properties = {
        "spring.cache.type=none",
        "spring.flyway.locations=filesystem:../ingestao-service/src/main/resources/db/migration,classpath:db/migration",
        "resilience4j.retry.instances.brasilApi.wait-duration=10ms"})
class BuscaIntegracaoTest {

    private static final Map<String, String> CEPS = Map.of(
            "/api/cep/v2/90040010", """
                    {"ibge":{"city":"4314902"},"location":{"coordinates":{"longitude":"-51.23","latitude":"-30.03"}}}""",
            "/api/cep/v2/90000001", """
                    {"ibge":{"city":"4314902"},"location":{"type":"Point","coordinates":{}}}""");

    @Container
    static PostgreSQLContainer<?> pg = new PostgreSQLContainer<>("postgres:16");
    static HttpServer brasilApi;

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) throws Exception {
        brasilApi = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        brasilApi.createContext("/", ex -> {
            String caminho = ex.getRequestURI().getPath();
            int status = caminho.endsWith("99999999") ? 500 : CEPS.containsKey(caminho) ? 200 : 404;
            byte[] corpo = CEPS.getOrDefault(caminho, "{}").getBytes(StandardCharsets.UTF_8);
            ex.getResponseHeaders().add("Content-Type", "application/json");
            ex.sendResponseHeaders(status, corpo.length);
            try (var os = ex.getResponseBody()) { os.write(corpo); }
        });
        brasilApi.start();
        r.add("busca.brasil-api-url", () -> "http://localhost:" + brasilApi.getAddress().getPort());
        r.add("spring.datasource.url", pg::getJdbcUrl);
        r.add("spring.datasource.username", pg::getUsername);
        r.add("spring.datasource.password", pg::getPassword);
    }

    @AfterAll
    static void fim() { brasilApi.stop(0); }

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void dados() {
        jdbc.execute("TRUNCATE estoque_snapshot, estabelecimento, medicamento");
        unidade(1, "LONGE", 431490, -30.10, -51.23);
        unidade(2, "PERTO", 431490, -30.04, -51.23);
        unidade(3, "SEM COORDENADA", 431490, null, null);
        unidade(4, "CIDADE VIZINHA", 430460, -29.92, -51.18);
        unidade(5, "OUTRO ESTADO", 261160, -8.05, -34.87);
        unidade(6, "SO VENCIDO", 431490, -30.03, -51.23);
        unidade(-1, "CNES -1", 431490, null, null);
        jdbc.update("INSERT INTO medicamento VALUES ('AMOX','1','AMOXICILINA 500 MG CÁPSULA','amoxicilina 500 mg capsula')");
        jdbc.update("INSERT INTO medicamento VALUES ('DIPI','2','DIPIRONA SÓDICA 500 MG','dipirona sodica 500 mg')");
        for (int cnes : new int[] {1, 2, 3, 4, 5, -1}) estoque(cnes, "AMOX", "A", 10, 100);
        estoque(2, "AMOX", "B", 5, 100);
        estoque(2, "AMOX", "VENCIDO", 1000, -1);
        estoque(6, "AMOX", "VENCIDO", 1000, -1);
        estoque(1, "DIPI", "D", 7, 100);
    }

    @Test
    void ordenaPorDistanciaSomaLotesValidosEToleraErroDeDigitacao() throws Exception {
        for (String termo : new String[] {"amoxicilina", "AMOXICILNA"}) {
            buscar(termo, "90040-010").andExpect(status().isOk())
                    .andExpect(jsonPath("$.unidades[*].nome", contains("PERTO", "LONGE", "CIDADE VIZINHA", "SEM COORDENADA")))
                    .andExpect(jsonPath("$.unidades[0].distanciaKm").value(1.1))
                    .andExpect(jsonPath("$.unidades[0].itens", hasSize(1)))
                    .andExpect(jsonPath("$.unidades[0].itens[0].quantidade").value(15.0))
                    .andExpect(jsonPath("$.unidades[3].distanciaKm").value(nullValue()));
        }
        buscar("amoxicilina", "90040-010").andExpect(jsonPath("$.origemDaPosicao").value("SERVICO_DE_CEP"));
        buscar("sódica", "90040010").andExpect(jsonPath("$.unidades[*].nome", contains("LONGE")));
    }

    @Test
    void cepSemCoordenadaBuscaNoMunicipio() throws Exception {
        buscar("amoxicilina", "90000001").andExpect(status().isOk())
                .andExpect(jsonPath("$.unidades[*].nome", containsInAnyOrder("PERTO", "LONGE", "SEM COORDENADA")))
                .andExpect(jsonPath("$.unidades[*].distanciaKm", everyItem(nullValue())))
                .andExpect(jsonPath("$.origemDaPosicao").value("INDISPONIVEL"));
    }

    @Test
    void medeADistanciaPelaRegiaoDoCepQuandoHaUnidadesSuficientes() throws Exception {
        jdbc.update("UPDATE estabelecimento SET cep = '90040999', latitude = -30.10 WHERE codigo_cnes IN (1, 5, 6)");
        jdbc.update("UPDATE estabelecimento SET longitude = -51.23 WHERE codigo_cnes = 5");
        buscar("dipirona", "90040010").andExpect(jsonPath("$.origemDaPosicao").value("REGIAO_DO_CEP"))
                .andExpect(jsonPath("$.unidades[0].nome").value("LONGE"))
                .andExpect(jsonPath("$.unidades[0].distanciaKm").value(0.0));
    }

    @Test
    void entradaInvalidaECepComFalha() throws Exception {
        buscar("amoxicilina", "123").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("CEP deve ter 8 dígitos"));
        buscar("am", "90040010").andExpect(status().isBadRequest());
        buscar("amoxicilina", "11111111").andExpect(status().isNotFound());
        buscar("amoxicilina", "99999999").andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.detail").value("Consulta de CEP indisponível, tente de novo"));
    }

    private ResultActions buscar(String medicamento, String cep) throws Exception {
        return mvc.perform(get("/api/v1/busca").param("medicamento", medicamento).param("cep", cep));
    }

    private void unidade(long cnes, String nome, int municipio, Double lat, Double lon) {
        jdbc.update("INSERT INTO estabelecimento (codigo_cnes, nome, codigo_municipio, latitude, longitude) VALUES (?,?,?,?,?)",
                cnes, nome, municipio, lat, lon);
    }

    private void estoque(long cnes, String catmat, String lote, int quantidade, int diasParaVencer) {
        jdbc.update("""
                INSERT INTO estoque_snapshot (data_coleta, codigo_cnes, codigo_catmat, numero_lote, quantidade, data_validade)
                VALUES (current_date, ?, ?, ?, ?, current_date + ?)""", cnes, catmat, lote, quantidade, diasParaVencer);
    }
}
