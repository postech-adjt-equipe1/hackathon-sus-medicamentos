package br.gov.sus.medicamentos.busca.usecase;

import br.gov.sus.medicamentos.busca.entity.Cep;
import br.gov.sus.medicamentos.busca.entity.DadoInvalidoException;
import br.gov.sus.medicamentos.busca.entity.LocalDoPaciente;
import br.gov.sus.medicamentos.busca.entity.UnidadeDeSaude;
import br.gov.sus.medicamentos.busca.usecase.dto.BuscaDTO;
import br.gov.sus.medicamentos.busca.usecase.dto.ResultadoDaBusca;
import br.gov.sus.medicamentos.busca.usecase.exception.CepNaoEncontradoException;
import br.gov.sus.medicamentos.busca.usecase.gateway.ICepGateway;
import br.gov.sus.medicamentos.busca.usecase.gateway.IUnidadeDeSaudeGateway;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;

public class BuscarMedicamentoUseCase {

    private static final int MINIMO_DE_LETRAS = 3;
    private static final int MAXIMO_DE_UNIDADES = 10;

    private final IUnidadeDeSaudeGateway unidadeGateway;
    private final ICepGateway cepGateway;
    private final Clock relogio;

    private BuscarMedicamentoUseCase(IUnidadeDeSaudeGateway unidadeGateway, ICepGateway cepGateway, Clock relogio) {
        this.unidadeGateway = unidadeGateway;
        this.cepGateway = cepGateway;
        this.relogio = relogio;
    }

    public static BuscarMedicamentoUseCase create(IUnidadeDeSaudeGateway unidadeGateway, ICepGateway cepGateway,
                                                  Clock relogio) {
        return new BuscarMedicamentoUseCase(unidadeGateway, cepGateway, relogio);
    }

    public ResultadoDaBusca run(BuscaDTO busca) {
        String medicamento = busca.medicamento() == null ? "" : busca.medicamento().trim();
        if (medicamento.length() < MINIMO_DE_LETRAS) {
            throw new DadoInvalidoException("Informe ao menos 3 letras do medicamento");
        }
        var cep = new Cep(busca.cep());
        var local = cepGateway.localizar(cep).orElseThrow(CepNaoEncontradoException::new)
                .refinadoCom(unidadeGateway.buscarPosicoesNaRegiao(cep));

        var hoje = LocalDate.now(relogio);
        var unidades = unidadeGateway.buscarComMedicamento(medicamento, local).stream()
                .filter(u -> u.atende(local))
                .map(u -> u.comEstoqueValidoEm(hoje))
                .filter(UnidadeDeSaude::temEstoque)
                .sorted(maisProximaPrimeiro(local))
                .limit(MAXIMO_DE_UNIDADES)
                .toList();
        return new ResultadoDaBusca(local, unidades);
    }

    private static Comparator<UnidadeDeSaude> maisProximaPrimeiro(LocalDoPaciente local) {
        return Comparator.<UnidadeDeSaude>comparingDouble(u -> u.distanciaKmAte(local).orElse(Double.MAX_VALUE))
                .thenComparingLong(UnidadeDeSaude::codigoCnes);
    }
}
