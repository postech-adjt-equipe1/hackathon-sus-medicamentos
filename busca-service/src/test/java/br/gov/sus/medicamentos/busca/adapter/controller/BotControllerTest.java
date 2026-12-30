package br.gov.sus.medicamentos.busca.adapter.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import br.gov.sus.medicamentos.busca.adapter.datasource.ConversaDTO;
import br.gov.sus.medicamentos.busca.adapter.datasource.EnderecoDoCepDTO;
import br.gov.sus.medicamentos.busca.adapter.datasource.ICepDataSource;
import br.gov.sus.medicamentos.busca.adapter.datasource.IConversaDataSource;
import br.gov.sus.medicamentos.busca.adapter.datasource.IEstoqueDataSource;
import br.gov.sus.medicamentos.busca.adapter.datasource.IInscricaoDataSource;
import br.gov.sus.medicamentos.busca.adapter.datasource.InscricaoAvisoDTO;
import br.gov.sus.medicamentos.busca.adapter.datasource.LoteEmEstoqueDTO;
import br.gov.sus.medicamentos.busca.usecase.exception.ConsultaDeCepIndisponivelException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BotControllerTest {

    private static final long PACIENTE = 7;
    private static final LocalDate HOJE = LocalDate.of(2027, 1, 10);

    private final IEstoqueDataSource estoque = mock(IEstoqueDataSource.class);
    private final ICepDataSource cep = mock(ICepDataSource.class);
    private final ConversasEmMemoria conversas = new ConversasEmMemoria();
    private final IInscricaoDataSource inscricoes = mock(IInscricaoDataSource.class);
    private final BotController bot = BotController.create(estoque, cep, conversas, inscricoes,
            Clock.fixed(Instant.parse("2027-01-10T12:00:00Z"), ZoneOffset.UTC));

    @BeforeEach
    void amoxicilinaEmDuasUnidades() {
        when(cep.buscar("90040010")).thenReturn(Optional.of(new EnderecoDoCepDTO(4314902, -30.03, -51.23)));
        when(estoque.buscarLotes(eq("amoxicilina"), any(), any(), any(), anyInt()))
                .thenReturn(List.of(lote(1, "UBS LONGE", -30.10), lote(2, "UBS PERTO", -30.04)));
    }

    @Test
    @DisplayName("Pergunta sem CEP: o bot pede o CEP e responde com as unidades por distância")
    void perguntaDoPlano() {
        assertTrue(responder("tem amoxicilina perto do centro?").startsWith("Qual é o seu CEP?"));

        String resposta = responder("90040-010");

        assertTrue(resposta.contains("UBS PERTO (1,1 km)\nRua A, 1 - Centro - PORTO ALEGRE/RS\nTelefone: 3333"), resposta);
        assertTrue(resposta.contains("• AMOXICILINA 500 MG: 12,5 em estoque"), resposta);
        assertTrue(resposta.contains("Estoque informado em 10/01/2027"), resposta);
        assertTrue(resposta.indexOf("UBS PERTO") < resposta.indexOf("UBS LONGE"));
    }

    @Test
    @DisplayName("Lembra o CEP para a próxima pergunta e o medicamento para o próximo CEP")
    void lembraDaConversa() {
        assertEquals("CEP anotado. Qual medicamento você procura?", responder("90040010"));
        assertTrue(responder("amoxicilina").startsWith("Encontrei amoxicilina perto do CEP 90040-010"));
        assertTrue(responder("dipirona").startsWith("Não encontrei dipirona em estoque perto do CEP 90040-010"));
        assertEquals("CEP não encontrado.", responder("11111111"));
    }

    @Test
    @DisplayName("Explica o erro em vez de ficar em silêncio")
    void erros() {
        assertEquals("CEP deve ter 8 dígitos.", responder("9004001"));
        assertEquals("Informe ao menos 3 letras do medicamento.", responder("am"));
        when(cep.buscar("22222222")).thenThrow(new ConsultaDeCepIndisponivelException(null));
        assertEquals("Consulta de CEP indisponível, tente de novo.", responder("amoxicilina 22222222"));
    }

    @Test
    @DisplayName("Comandos e saudações mostram a ajuda; /apagar remove os dados")
    void comandos() {
        assertEquals(responder("/start"), responder("bom dia!"));
        responder("amoxicilina 90040010");
        assertFalse(conversas.dados.isEmpty());
        assertEquals("Pronto, apaguei os seus dados e cancelei os seus avisos.", responder("/apagar"));
        assertTrue(conversas.dados.isEmpty());
        verify(inscricoes).removerTodasDoChat(PACIENTE);
    }

    @Test
    @DisplayName("Sem estoque, oferece o aviso num botão que já leva o medicamento")
    void ofereceAviso() {
        assertNull(bot.responder(PACIENTE, "amoxicilina 90040010").botao());

        var botao = bot.responder(PACIENTE, "dipirona sódica").botao();
        assertEquals("/avisar dipirona sódica", botao.comando());

        responder("losartana");
        assertTrue(responder(botao.comando()).startsWith("Combinado! Escrevo aqui quando dipirona sódica chegar"));
        verify(inscricoes).salvar(new InscricaoAvisoDTO(PACIENTE, "dipirona sódica", 431490, -30.03, -51.23));

        String nomeLongo = "medicamento-de-nome-bem-comprido-que-nao-cabe-no-limite-do-botao";
        assertEquals("/avisar", bot.responder(PACIENTE, nomeLongo).botao().comando());
    }

    @Test
    @DisplayName("/avisar sem pesquisa anterior explica o que falta")
    void avisarSemDados() {
        assertTrue(responder("/avisar").startsWith("Preciso do medicamento e do seu CEP"));
        verifyNoInteractions(inscricoes);
    }

    private String responder(String texto) {
        return bot.responder(PACIENTE, texto).texto();
    }

    private static LoteEmEstoqueDTO lote(long cnes, String nome, double latitude) {
        return new LoteEmEstoqueDTO(cnes, nome, "Rua A", "1", "Centro", "PORTO ALEGRE", "RS", "3333", 431490, latitude,
                -51.23, "AMOX", "AMOXICILINA 500 MG", new BigDecimal("12.50"), HOJE, HOJE);
    }

    private static class ConversasEmMemoria implements IConversaDataSource {
        private final Map<Long, ConversaDTO> dados = new HashMap<>();

        @Override
        public Optional<ConversaDTO> buscar(long chatId) { return Optional.ofNullable(dados.get(chatId)); }

        @Override
        public void salvar(ConversaDTO conversa) { dados.put(conversa.chatId(), conversa); }

        @Override
        public void apagar(long chatId) { dados.remove(chatId); }
    }
}
