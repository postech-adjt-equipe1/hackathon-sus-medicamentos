package br.gov.sus.medicamentos.busca.infrastructure;

import static org.junit.jupiter.api.Assertions.*;

import br.gov.sus.medicamentos.busca.adapter.controller.BuscaController;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers
@DirtiesContext
@SpringBootTest(properties = "spring.flyway.locations="
        + "filesystem:../ingestao-service/src/main/resources/db/migration,classpath:db/migration")
class CacheIntegracaoTest {

    private static final AtomicInteger consultasDeCep = new AtomicInteger();

    @Container
    static PostgreSQLContainer<?> pg = new PostgreSQLContainer<>("postgres:16");

    @Container
    static GenericContainer<?> redis = new GenericContainer<>("redis:7-alpine").withExposedPorts(6379);

    static HttpServer brasilApi;

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) throws Exception {
        brasilApi = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        brasilApi.createContext("/", ex -> {
            consultasDeCep.incrementAndGet();
            byte[] corpo = """
                    {"ibge":{"city":"4314902"},"location":{"coordinates":{"longitude":"-51.23","latitude":"-30.03"}}}"""
                    .getBytes(StandardCharsets.UTF_8);
            ex.getResponseHeaders().add("Content-Type", "application/json");
            ex.sendResponseHeaders(200, corpo.length);
            try (var os = ex.getResponseBody()) { os.write(corpo); }
        });
        brasilApi.start();
        r.add("busca.brasil-api-url", () -> "http://localhost:" + brasilApi.getAddress().getPort());
        r.add("spring.datasource.url", pg::getJdbcUrl);
        r.add("spring.datasource.username", pg::getUsername);
        r.add("spring.datasource.password", pg::getPassword);
        r.add("spring.data.redis.host", redis::getHost);
        r.add("spring.data.redis.port", redis::getFirstMappedPort);
    }

    @AfterAll
    static void fim() { brasilApi.stop(0); }

    @Autowired BuscaController busca;
    @Autowired JdbcTemplate jdbc;

    @Test
    @DisplayName("Segunda busca igual sai do cache, e a busca continua funcionando sem o Redis")
    void usaOCacheESobreviveSemEle() {
        jdbc.update("INSERT INTO estabelecimento (codigo_cnes, nome, codigo_municipio) VALUES (1, 'UBS CENTRO', 431490)");
        jdbc.update("INSERT INTO medicamento VALUES ('AMOX', '1', 'AMOXICILINA 500 MG', 'amoxicilina 500 mg')");
        jdbc.update("INSERT INTO estoque_snapshot (data_coleta, codigo_cnes, codigo_catmat, quantidade, data_validade) "
                + "VALUES (current_date, 1, 'AMOX', 10, current_date + 30)");

        var primeira = busca.buscar("amoxicilina", "90040010");
        assertEquals(1, primeira.unidades().size());
        jdbc.execute("TRUNCATE estoque_snapshot");

        assertEquals(primeira, busca.buscar("amoxicilina", "90040010"));
        assertEquals(1, consultasDeCep.get());

        redis.stop();

        assertTrue(busca.buscar("amoxicilina", "90040010").unidades().isEmpty());
        assertEquals(2, consultasDeCep.get());
    }
}
