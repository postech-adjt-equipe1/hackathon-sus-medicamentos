package br.gov.sus.medicamentos.busca.adapter.controller;

import br.gov.sus.medicamentos.busca.adapter.datasource.ICepDataSource;
import br.gov.sus.medicamentos.busca.adapter.datasource.IEstoqueDataSource;
import br.gov.sus.medicamentos.busca.adapter.gateway.CepGateway;
import br.gov.sus.medicamentos.busca.adapter.gateway.UnidadeDeSaudeGateway;
import br.gov.sus.medicamentos.busca.adapter.presenter.BuscaPresenter;
import br.gov.sus.medicamentos.busca.adapter.presenter.BuscaRespostaDTO;
import br.gov.sus.medicamentos.busca.usecase.BuscarMedicamentoUseCase;
import br.gov.sus.medicamentos.busca.usecase.dto.BuscaDTO;
import java.time.Clock;

public class BuscaController {

    private final BuscarMedicamentoUseCase buscarMedicamento;

    private BuscaController(BuscarMedicamentoUseCase buscarMedicamento) {
        this.buscarMedicamento = buscarMedicamento;
    }

    public static BuscaController create(IEstoqueDataSource estoque, ICepDataSource cep, Clock relogio) {
        return new BuscaController(BuscarMedicamentoUseCase.create(
                new UnidadeDeSaudeGateway(estoque), new CepGateway(cep), relogio));
    }

    public BuscaRespostaDTO buscar(String medicamento, String cep) {
        return BuscaPresenter.toDTO(buscarMedicamento.run(new BuscaDTO(medicamento, cep)));
    }
}
