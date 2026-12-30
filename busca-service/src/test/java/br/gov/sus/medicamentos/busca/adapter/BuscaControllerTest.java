package br.gov.sus.medicamentos.busca.adapter;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import br.gov.sus.medicamentos.busca.adapter.controller.BuscaController;
import br.gov.sus.medicamentos.busca.adapter.datasource.EnderecoDoCepDTO;
import br.gov.sus.medicamentos.busca.adapter.datasource.ICepDataSource;
import br.gov.sus.medicamentos.busca.adapter.datasource.IEstoqueDataSource;
import br.gov.sus.medicamentos.busca.adapter.datasource.LoteEmEstoqueDTO;
import br.gov.sus.medicamentos.busca.usecase.exception.CepNaoEncontradoException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BuscaControllerTest {

    private static final LocalDate HOJE = LocalDate.of(2027, 1, 10);

    private final IEstoqueDataSource estoque = mock(IEstoqueDataSource.class);
    private final ICepDataSource cep = mock(ICepDataSource.class);
    private final BuscaController controller =
            BuscaController.create(estoque, cep, Clock.fixed(Instant.parse("2027-01-10T12:00:00Z"), ZoneOffset.UTC));

    @Test
    @DisplayName("Agrupa os lotes por unidade e medicamento e arredonda a distância")
    void agrupaEFormata() {
        when(cep.buscar("90040010")).thenReturn(Optional.of(new EnderecoDoCepDTO(4314902, -30.03, -51.23)));
        when(estoque.buscarLotes("amoxicilina", 431490, -30.03, -51.23, 50)).thenReturn(List.of(
                lote(1, "AMOX", 10, -30.04, -51.23), lote(2, "AMOX", 3, 0.0, 0.0),
                lote(1, "AMOX", 5, -30.04, -51.23), lote(1, "AMOX+CLAV", 1, -30.04, -51.23)));

        var resposta = controller.buscar("amoxicilina", "90040-010");

        assertEquals("SERVICO_DE_CEP", resposta.origemDaPosicao());
        assertEquals(2, resposta.unidades().size());
        var primeira = resposta.unidades().get(0);
        assertEquals(1.1, primeira.distanciaKm());
        assertEquals("Rua A", primeira.logradouro());
        assertEquals(List.of("AMOX", "AMOX+CLAV"), primeira.itens().stream().map(i -> i.codigoCatmat()).toList());
        assertEquals(new BigDecimal(15), primeira.itens().get(0).quantidade());
        assertNull(resposta.unidades().get(1).distanciaKm(), "coordenada 0,0 da fonte não é uma posição");
    }

    @Test
    @DisplayName("CEP sem município e sem coordenada conta como não encontrado")
    void cepSemLocal() {
        when(cep.buscar("90040010")).thenReturn(Optional.of(new EnderecoDoCepDTO(null, null, null)));
        assertThrows(CepNaoEncontradoException.class, () -> controller.buscar("amoxicilina", "90040010"));
    }

    private static LoteEmEstoqueDTO lote(long cnes, String catmat, int quantidade, double lat, double lon) {
        return new LoteEmEstoqueDTO(cnes, "UBS " + cnes, "Rua A", "1", "Centro", "PORTO ALEGRE", "RS", null, 431490,
                lat, lon, catmat, catmat, new BigDecimal(quantidade), HOJE, HOJE);
    }
}
