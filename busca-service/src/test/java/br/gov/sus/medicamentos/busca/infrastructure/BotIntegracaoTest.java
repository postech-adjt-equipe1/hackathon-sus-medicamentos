package br.gov.sus.medicamentos.busca.infrastructure;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

import br.gov.sus.medicamentos.busca.adapter.controller.AvisoController;
import br.gov.sus.medicamentos.busca.adapter.datasource.EnderecoDoCepDTO;
import br.gov.sus.medicamentos.busca.adapter.datasource.ICepDataSource;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers
@DirtiesContext
@SpringBootTest(properties = {
        "spring.cache.type=none",
        "spring.flyway.locations="
                + "filesystem:../ingestao-service/src/main/resources/db/migration,classpath:db/migration",
        "spring.rabbitmq.listener.simple.auto-startup=false"})
class BotIntegracaoTest {

    private static final TelegramFalso telegram = new TelegramFalso();

    @Container
    static PostgreSQLContainer<?> pg = new PostgreSQLContainer<>("postgres:16");

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("busca.telegram.url", telegram::url);
        r.add("busca.telegram.token", () -> TelegramFalso.TOKEN);
        r.add("spring.datasource.url", pg::getJdbcUrl);
        r.add("spring.datasource.username", pg::getUsername);
        r.add("spring.datasource.password", pg::getPassword);
    }

    @Autowired JdbcTemplate jdbc;
    @Autowired AvisoController avisos;
    @MockBean ICepDataSource cep;

    @BeforeEach
    void umaUnidadeComAmoxicilina() {
        when(cep.buscar("90040010")).thenReturn(Optional.of(new EnderecoDoCepDTO(4314902, -30.03, -51.23)));
        jdbc.execute("TRUNCATE estoque_snapshot, estabelecimento, medicamento, conversa, inscricao_aviso");
        jdbc.update("INSERT INTO estabelecimento (codigo_cnes, nome, codigo_municipio, latitude, longitude) "
                + "VALUES (1, 'UBS CENTRO', 431490, -30.04, -51.23)");
        jdbc.update("INSERT INTO medicamento VALUES ('AMOX', '1', 'AMOXICILINA 500 MG', 'amoxicilina 500 mg')");
        jdbc.update("INSERT INTO estoque_snapshot (data_coleta, codigo_cnes, codigo_catmat, quantidade) "
                + "VALUES (current_date, 1, 'AMOX', 10)");
    }

    @Test
    @DisplayName("Paciente pergunta no Telegram e recebe a unidade com o medicamento")
    void conversaCompleta() {
        telegram.pacienteEscreve(7, "private", "tem amoxicilina perto do centro?");
        var pergunta = telegram.proximaResposta();
        assertEquals(7, pergunta.get("chat_id").asLong());
        assertTrue(pergunta.get("text").asText().startsWith("Qual é o seu CEP?"));

        telegram.pacienteEscreve(-9, "group", "amoxicilina 90040010");
        telegram.pacienteEscreve(7, "private", "90040-010");
        var resposta = telegram.proximaResposta();
        assertEquals(7, resposta.get("chat_id").asLong());
        assertTrue(resposta.get("text").asText().contains("UBS CENTRO (1,1 km)"));

        telegram.pacienteEscreve(7, "private", "/apagar");
        telegram.proximaResposta();
        assertEquals(0, jdbc.queryForObject("SELECT count(*) FROM conversa", Integer.class));
    }

    @Test
    @DisplayName("Paciente toca em \"Me avise\" e recebe um único aviso quando o medicamento volta")
    void meAvise() {
        telegram.pacienteEscreve(7, "private", "dipirona 90040010");
        var semEstoque = telegram.proximaResposta();
        var botao = semEstoque.at("/reply_markup/inline_keyboard/0/0");
        assertEquals("Me avise quando chegar", botao.get("text").asText());

        telegram.pacienteTocaNoBotao(7, botao.get("callback_data").asText());
        assertTrue(telegram.proximaResposta().get("text").asText().startsWith("Combinado!"));
        telegram.pacienteEscreve(7, "private", "/avisar Dipirona");
        telegram.proximaResposta();

        avisos.itemVoltou(1, "PARACETAMOL 500 MG", 10);
        avisos.itemVoltou(1, "DIPIRONA SÓDICA 500 MG", 10);
        avisos.itemVoltou(1, "DIPIRONA SÓDICA 500 MG", 10);

        String aviso = telegram.proximaResposta().get("text").asText();
        assertTrue(aviso.startsWith("Chegou! DIPIRONA SÓDICA 500 MG voltou ao estoque:\n\nUBS CENTRO (1,1 km)"), aviso);
        assertEquals(0, jdbc.queryForObject("SELECT count(*) FROM inscricao_aviso", Integer.class));
        assertFalse(telegram.haRespostaPendente());
    }
}
