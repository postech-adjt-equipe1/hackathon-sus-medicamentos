package br.gov.sus.medicamentos.busca.infrastructure;

import static org.junit.jupiter.api.Assertions.*;

import br.gov.sus.medicamentos.events.EventosTopologia;
import br.gov.sus.medicamentos.busca.infrastructure.mensageria.FilasDaBusca;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.RabbitMQContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers
@DirtiesContext
@SpringBootTest(properties = {
        "spring.cache.type=none",
        "spring.flyway.locations="
                + "filesystem:../ingestao-service/src/main/resources/db/migration,classpath:db/migration",
        "spring.rabbitmq.listener.simple.retry.max-attempts=2",
        "spring.rabbitmq.listener.simple.retry.initial-interval=100ms"})
class AvisoPorEventoIntegracaoTest {

    private static final TelegramFalso telegram = new TelegramFalso();

    @Container
    static PostgreSQLContainer<?> pg = new PostgreSQLContainer<>("postgres:16");

    @Container
    static RabbitMQContainer rabbit = new RabbitMQContainer("rabbitmq:3-management");

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("busca.telegram.url", telegram::url);
        r.add("busca.telegram.token", () -> TelegramFalso.TOKEN);
        r.add("spring.datasource.url", pg::getJdbcUrl);
        r.add("spring.datasource.username", pg::getUsername);
        r.add("spring.datasource.password", pg::getPassword);
        r.add("spring.rabbitmq.host", rabbit::getHost);
        r.add("spring.rabbitmq.port", rabbit::getAmqpPort);
        r.add("spring.rabbitmq.username", rabbit::getAdminUsername);
        r.add("spring.rabbitmq.password", rabbit::getAdminPassword);
    }

    @Autowired JdbcTemplate jdbc;
    @Autowired RabbitTemplate rabbitTemplate;

    @Test
    @DisplayName("Evento avisa o paciente uma vez; mensagem inválida vai para a fila de falhas")
    void eventoAvisaOPaciente() {
        jdbc.update("INSERT INTO estabelecimento (codigo_cnes, nome, codigo_municipio) VALUES (1, 'UBS CENTRO', 431490)");
        jdbc.update("INSERT INTO inscricao_aviso (chat_id, medicamento, codigo_municipio) VALUES (7, 'amoxicilina', 431490)");

        publicar("isto não é um evento");
        publicar("""
                {"eventId":"3f0c5c1e-6a53-4b52-9a53-0d6f0c0c1a11","ocorridoEm":"2027-01-03T12:00:00Z","codigoCnes":1,
                "codigoMunicipio":431490,"codigoCatmat":"AMOX","descricaoProduto":"AMOXICILINA 500 MG","quantidade":30}""");

        var aviso = telegram.proximaResposta();
        assertNotNull(aviso, "o aviso não chegou");
        assertEquals(7, aviso.get("chat_id").asLong());
        assertTrue(aviso.get("text").asText().startsWith("Chegou! AMOXICILINA 500 MG voltou ao estoque:\n\nUBS CENTRO"));
        assertNotNull(rabbitTemplate.receive(FilasDaBusca.ITEM_VOLTOU_COM_FALHA, 5000), "faltou a mensagem inválida");
    }

    private void publicar(String json) {
        Message mensagem = MessageBuilder.withBody(json.getBytes(StandardCharsets.UTF_8))
                .setContentType("application/json").build();
        rabbitTemplate.send(EventosTopologia.EXCHANGE, EventosTopologia.RK_ITEM_VOLTOU, mensagem);
    }
}
