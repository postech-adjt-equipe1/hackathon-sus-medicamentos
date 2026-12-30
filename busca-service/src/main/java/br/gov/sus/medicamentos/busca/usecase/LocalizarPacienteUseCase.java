package br.gov.sus.medicamentos.busca.usecase;

import br.gov.sus.medicamentos.busca.entity.Cep;
import br.gov.sus.medicamentos.busca.entity.LocalDoPaciente;
import br.gov.sus.medicamentos.busca.usecase.exception.CepNaoEncontradoException;
import br.gov.sus.medicamentos.busca.usecase.gateway.ICepGateway;
import br.gov.sus.medicamentos.busca.usecase.gateway.IUnidadeDeSaudeGateway;

public class LocalizarPacienteUseCase {

    private final ICepGateway cepGateway;
    private final IUnidadeDeSaudeGateway unidadeGateway;

    private LocalizarPacienteUseCase(ICepGateway cepGateway, IUnidadeDeSaudeGateway unidadeGateway) {
        this.cepGateway = cepGateway;
        this.unidadeGateway = unidadeGateway;
    }

    public static LocalizarPacienteUseCase create(ICepGateway cepGateway, IUnidadeDeSaudeGateway unidadeGateway) {
        return new LocalizarPacienteUseCase(cepGateway, unidadeGateway);
    }

    public LocalDoPaciente run(Cep cep) {
        return cepGateway.localizar(cep).orElseThrow(CepNaoEncontradoException::new)
                .refinadoCom(unidadeGateway.buscarPosicoesNaRegiao(cep));
    }
}
