package br.gov.sus.medicamentos.busca.usecase;

import br.gov.sus.medicamentos.busca.entity.Cep;
import br.gov.sus.medicamentos.busca.entity.LocalDoPaciente;
import br.gov.sus.medicamentos.busca.entity.NomeDeMedicamento;
import br.gov.sus.medicamentos.busca.entity.UnidadeDeSaude;
import br.gov.sus.medicamentos.busca.usecase.dto.BuscaDTO;
import br.gov.sus.medicamentos.busca.usecase.dto.ResultadoDaBusca;
import br.gov.sus.medicamentos.busca.usecase.gateway.ICepGateway;
import br.gov.sus.medicamentos.busca.usecase.gateway.IUnidadeDeSaudeGateway;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;

public class BuscarMedicamentoUseCase {

    private static final int MAXIMO_DE_UNIDADES = 10;

    private final IUnidadeDeSaudeGateway unidadeGateway;
    private final LocalizarPacienteUseCase localizarPaciente;
    private final Clock relogio;

    private BuscarMedicamentoUseCase(IUnidadeDeSaudeGateway unidadeGateway, LocalizarPacienteUseCase localizarPaciente,
                                     Clock relogio) {
        this.unidadeGateway = unidadeGateway;
        this.localizarPaciente = localizarPaciente;
        this.relogio = relogio;
    }

    public static BuscarMedicamentoUseCase create(IUnidadeDeSaudeGateway unidadeGateway, ICepGateway cepGateway,
                                                  Clock relogio) {
        return new BuscarMedicamentoUseCase(unidadeGateway,
                LocalizarPacienteUseCase.create(cepGateway, unidadeGateway), relogio);
    }

    public ResultadoDaBusca run(BuscaDTO busca) {
        var medicamento = new NomeDeMedicamento(busca.medicamento());
        var cep = new Cep(busca.cep());
        var local = localizarPaciente.run(cep);

        var hoje = LocalDate.now(relogio);
        var unidades = unidadeGateway.buscarComMedicamento(medicamento.valor(), local).stream()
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
