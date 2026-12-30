package br.gov.sus.medicamentos.busca.entity;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class EntidadesTest {

    private static final LocalDate HOJE = LocalDate.of(2027, 1, 10);
    private static final Coordenada CENTRO = new Coordenada(-30.03, -51.23);

    @Test
    @DisplayName("CEP aceita pontuação e sabe a própria região")
    void cepValido() {
        assertEquals("90040010", new Cep(" 90.040-010").digitos());
        assertEquals("90040", new Cep("90040010").regiao());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "123", "900400101", "9004001a"})
    @DisplayName("Não existe CEP inválido")
    void cepInvalido(String digitos) {
        assertThrows(DadoInvalidoException.class, () -> new Cep(digitos));
    }

    @Test
    @DisplayName("Coordenada mede a distância e recusa ponto fora do Brasil")
    void coordenada() {
        assertEquals(0, CENTRO.distanciaKmAte(CENTRO));
        assertEquals(357.4, new Coordenada(-22.9068, -43.1729).distanciaKmAte(new Coordenada(-23.5505, -46.6333)), 5);
        assertThrows(DadoInvalidoException.class, () -> new Coordenada(0, 0));
        assertThrows(DadoInvalidoException.class, () -> new Coordenada(Double.NaN, -51));
    }

    @Test
    @DisplayName("Mediana ignora um cadastro com posição errada")
    void mediana() {
        var errada = new Coordenada(-9.5, -35.7);
        assertEquals(new Coordenada(-30.02, -51.22),
                Coordenada.mediana(List.of(errada, new Coordenada(-30.02, -51.22), CENTRO)));
        assertEquals(-30.0, Coordenada.mediana(List.of(new Coordenada(-29, -51), new Coordenada(-31, -51))).latitude());
        assertThrows(DadoInvalidoException.class, () -> Coordenada.mediana(List.of()));
    }

    @Test
    @DisplayName("Local só é refinado com pelo menos 3 unidades na região do CEP")
    void localDoPaciente() {
        var perto = new Coordenada(-30.10, -51.20);
        var local = LocalDoPaciente.create(431490, CENTRO);

        assertEquals(CENTRO, local.refinadoCom(List.of(perto, perto)).coordenada());
        assertEquals(LocalDoPaciente.Origem.SERVICO_DE_CEP, local.origem());

        var refinado = local.refinadoCom(List.of(perto, perto, perto));
        assertEquals(perto, refinado.coordenada());
        assertEquals(LocalDoPaciente.Origem.REGIAO_DO_CEP, refinado.origem());
        assertEquals(431490, refinado.codigoMunicipio());

        assertThrows(DadoInvalidoException.class, () -> LocalDoPaciente.create(null, null));
    }

    @Test
    @DisplayName("Lote vale até o fim do dia da validade")
    void lote() {
        assertFalse(lote(1, HOJE).vencidoEm(HOJE));
        assertTrue(lote(1, HOJE.minusDays(1)).vencidoEm(HOJE));
        assertFalse(lote(1, null).vencidoEm(HOJE));
        assertThrows(DadoInvalidoException.class, () -> lote(-1, HOJE));
        assertThrows(DadoInvalidoException.class, () -> new Lote(null, HOJE));
    }

    @Test
    @DisplayName("Unidade descarta lotes vencidos e itens que ficaram sem saldo")
    void estoqueValido() {
        var unidade = unidade(431490, CENTRO,
                new ItemDeEstoque("AMOX", "AMOXICILINA", List.of(lote(10, HOJE), lote(5, null), lote(99, HOJE.minusDays(1)))),
                new ItemDeEstoque("DIPI", "DIPIRONA", List.of(lote(7, HOJE.minusDays(1)))));

        var valida = unidade.comEstoqueValidoEm(HOJE);

        assertEquals(1, valida.itens().size());
        assertEquals(new BigDecimal(15), valida.itens().get(0).saldo());
        assertTrue(valida.temEstoque());
        assertFalse(unidade.comEstoqueValidoEm(HOJE.plusYears(1)).itens().stream().anyMatch(i -> i.codigoCatmat().equals("DIPI")));
        assertFalse(unidade(431490, CENTRO).temEstoque());
    }

    @Test
    @DisplayName("Unidade atende o próprio município ou até 50 km")
    void atende() {
        var paciente = LocalDoPaciente.create(431490, CENTRO);
        var a48Km = new Coordenada(-29.60, -51.23);
        var a53Km = new Coordenada(-29.55, -51.23);
        assertTrue(unidade(431490, null).atende(paciente));
        assertTrue(unidade(1, a48Km).atende(paciente));
        assertFalse(unidade(1, a53Km).atende(paciente));
        assertFalse(unidade(1, null).atende(paciente));
        assertFalse(unidade(1, CENTRO).atende(LocalDoPaciente.create(431490, null)));
        assertTrue(unidade(1, null).distanciaKmAte(paciente).isEmpty());
    }

    @Test
    @DisplayName("Não existe unidade sem CNES identificado")
    void unidadeSemCnes() {
        assertThrows(DadoInvalidoException.class,
                () -> UnidadeDeSaude.create(0, "CNES 0", null, null, 431490, null, HOJE, List.of()));
    }

    private static Lote lote(int quantidade, LocalDate validade) {
        return new Lote(new BigDecimal(quantidade), validade);
    }

    private static UnidadeDeSaude unidade(int municipio, Coordenada coordenada, ItemDeEstoque... itens) {
        return UnidadeDeSaude.create(1, "UBS", new Endereco(null, null, null, null, null), null, municipio, coordenada,
                HOJE, List.of(itens));
    }
}
