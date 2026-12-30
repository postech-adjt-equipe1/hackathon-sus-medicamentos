package br.gov.sus.medicamentos.busca.usecase;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import br.gov.sus.medicamentos.busca.entity.*;
import br.gov.sus.medicamentos.busca.usecase.dto.BuscaDTO;
import br.gov.sus.medicamentos.busca.usecase.exception.CepNaoEncontradoException;
import br.gov.sus.medicamentos.busca.usecase.gateway.ICepGateway;
import br.gov.sus.medicamentos.busca.usecase.gateway.IUnidadeDeSaudeGateway;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.stream.LongStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BuscarMedicamentoUseCaseTest {

    private static final LocalDate HOJE = LocalDate.of(2027, 1, 10);
    private static final Clock RELOGIO = Clock.fixed(Instant.parse("2027-01-10T12:00:00Z"), ZoneOffset.UTC);
    private static final int MUNICIPIO = 431490;

    private final IUnidadeDeSaudeGateway unidades = mock(IUnidadeDeSaudeGateway.class);
    private final ICepGateway ceps = mock(ICepGateway.class);
    private final BuscarMedicamentoUseCase buscar = BuscarMedicamentoUseCase.create(unidades, ceps, RELOGIO);

    @BeforeEach
    void pacienteNoCentro() {
        when(ceps.localizar(new Cep("90040010")))
                .thenReturn(Optional.of(LocalDoPaciente.create(MUNICIPIO, new Coordenada(-30.03, -51.23))));
    }

    @Test
    @DisplayName("Ordena por distância, deixa sem coordenada no fim e tira vencido e fora do raio")
    void ordenaEFiltra() {
        when(unidades.buscarComMedicamento(eq("amoxicilina"), any())).thenReturn(List.of(
                unidade(1, MUNICIPIO, null, HOJE),
                unidade(2, MUNICIPIO, new Coordenada(-30.10, -51.23), HOJE),
                unidade(3, MUNICIPIO, new Coordenada(-30.04, -51.23), HOJE),
                unidade(4, MUNICIPIO, new Coordenada(-30.03, -51.23), HOJE.minusDays(1)),
                unidade(5, 999999, new Coordenada(-8.05, -34.87), HOJE)));

        assertEquals(List.of(3L, 2L, 1L), cnes(" amoxicilina "));
    }

    @Test
    @DisplayName("Mede a partir da região do CEP quando há unidades suficientes nela")
    void usaRegiaoDoCep() {
        var regiao = new Coordenada(-30.10, -51.23);
        when(unidades.buscarPosicoesNaRegiao(new Cep("90040010"))).thenReturn(List.of(regiao, regiao, regiao));
        when(unidades.buscarComMedicamento(any(), any())).thenReturn(List.of(
                unidade(1, MUNICIPIO, new Coordenada(-30.04, -51.23), HOJE),
                unidade(2, MUNICIPIO, new Coordenada(-30.11, -51.23), HOJE)));

        assertEquals(List.of(2L, 1L), cnes("amoxicilina"));
    }

    @Test
    @DisplayName("Devolve no máximo 10 unidades")
    void limita() {
        when(unidades.buscarComMedicamento(any(), any())).thenReturn(
                LongStream.rangeClosed(1, 12).mapToObj(i -> unidade(i, MUNICIPIO, null, HOJE)).toList());

        assertEquals(LongStream.rangeClosed(1, 10).boxed().toList(), cnes("amoxicilina"));
    }

    @Test
    @DisplayName("Entrada inválida nem consulta os gateways")
    void entradaInvalida() {
        for (var busca : List.of(new BuscaDTO("am", "90040010"), new BuscaDTO(null, "90040010"),
                new BuscaDTO("amoxicilina", "123"), new BuscaDTO("amoxicilina", null))) {
            assertThrows(DadoInvalidoException.class, () -> buscar.run(busca));
        }
        verifyNoInteractions(unidades, ceps);
    }

    @Test
    @DisplayName("Avisa quando o CEP não existe")
    void cepInexistente() {
        assertThrows(CepNaoEncontradoException.class, () -> buscar.run(new BuscaDTO("amoxicilina", "11111111")));
    }

    private List<Long> cnes(String medicamento) {
        return buscar.run(new BuscaDTO(medicamento, "90040-010")).unidades().stream()
                .map(UnidadeDeSaude::codigoCnes).toList();
    }

    private static UnidadeDeSaude unidade(long cnes, int municipio, Coordenada coordenada, LocalDate validade) {
        return UnidadeDeSaude.create(cnes, "UBS " + cnes, new Endereco(null, null, null, null, null), null, municipio,
                coordenada, HOJE, List.of(new ItemDeEstoque("AMOX", "AMOXICILINA", List.of(new Lote(BigDecimal.TEN, validade)))));
    }
}
