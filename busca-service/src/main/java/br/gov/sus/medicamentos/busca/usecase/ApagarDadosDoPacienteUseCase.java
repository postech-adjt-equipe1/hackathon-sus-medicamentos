package br.gov.sus.medicamentos.busca.usecase;

import br.gov.sus.medicamentos.busca.usecase.gateway.IConversaGateway;
import br.gov.sus.medicamentos.busca.usecase.gateway.IInscricaoGateway;

public class ApagarDadosDoPacienteUseCase {

    private final IConversaGateway conversaGateway;
    private final IInscricaoGateway inscricaoGateway;

    private ApagarDadosDoPacienteUseCase(IConversaGateway conversaGateway, IInscricaoGateway inscricaoGateway) {
        this.conversaGateway = conversaGateway;
        this.inscricaoGateway = inscricaoGateway;
    }

    public static ApagarDadosDoPacienteUseCase create(IConversaGateway conversaGateway,
                                                      IInscricaoGateway inscricaoGateway) {
        return new ApagarDadosDoPacienteUseCase(conversaGateway, inscricaoGateway);
    }

    public void run(long contato) {
        inscricaoGateway.removerTodasDoPaciente(contato);
        conversaGateway.apagar(contato);
    }
}
