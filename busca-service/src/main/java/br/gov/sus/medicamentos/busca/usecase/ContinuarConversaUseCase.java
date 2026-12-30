package br.gov.sus.medicamentos.busca.usecase;

import br.gov.sus.medicamentos.busca.entity.Cep;
import br.gov.sus.medicamentos.busca.entity.Conversa;
import br.gov.sus.medicamentos.busca.entity.NomeDeMedicamento;
import br.gov.sus.medicamentos.busca.usecase.dto.MensagemDTO;
import br.gov.sus.medicamentos.busca.usecase.gateway.IConversaGateway;

public class ContinuarConversaUseCase {

    private final IConversaGateway gateway;

    private ContinuarConversaUseCase(IConversaGateway gateway) {
        this.gateway = gateway;
    }

    public static ContinuarConversaUseCase create(IConversaGateway gateway) {
        return new ContinuarConversaUseCase(gateway);
    }

    public Conversa run(MensagemDTO mensagem) {
        var medicamento = mensagem.medicamento() == null ? null : new NomeDeMedicamento(mensagem.medicamento());
        var cep = mensagem.cep() == null ? null : new Cep(mensagem.cep());
        var conversa = gateway.buscar(mensagem.contato()).orElseGet(() -> Conversa.nova(mensagem.contato()))
                .atualizadaCom(medicamento, cep);
        gateway.salvar(conversa);
        return conversa;
    }
}
