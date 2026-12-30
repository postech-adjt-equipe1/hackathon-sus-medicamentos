package br.gov.sus.medicamentos.busca.usecase;

import br.gov.sus.medicamentos.busca.usecase.gateway.IConversaGateway;

public class ApagarDadosDoPacienteUseCase {

    private final IConversaGateway conversaGateway;

    private ApagarDadosDoPacienteUseCase(IConversaGateway conversaGateway) {
        this.conversaGateway = conversaGateway;
    }

    public static ApagarDadosDoPacienteUseCase create(IConversaGateway conversaGateway) {
        return new ApagarDadosDoPacienteUseCase(conversaGateway);
    }

    public void run(long contato) {
        conversaGateway.apagar(contato);
    }
}
