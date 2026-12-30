package br.gov.sus.medicamentos.busca.adapter.gateway;

import br.gov.sus.medicamentos.busca.adapter.datasource.ConversaDTO;
import br.gov.sus.medicamentos.busca.adapter.datasource.IConversaDataSource;
import br.gov.sus.medicamentos.busca.entity.Cep;
import br.gov.sus.medicamentos.busca.entity.Conversa;
import br.gov.sus.medicamentos.busca.entity.NomeDeMedicamento;
import br.gov.sus.medicamentos.busca.usecase.gateway.IConversaGateway;
import java.util.Optional;

public class ConversaGateway implements IConversaGateway {

    private final IConversaDataSource dataSource;

    public ConversaGateway(IConversaDataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Optional<Conversa> buscar(long contato) {
        return dataSource.buscar(contato).map(c -> new Conversa(c.chatId(),
                c.medicamento() == null ? null : new NomeDeMedicamento(c.medicamento()),
                c.cep() == null ? null : new Cep(c.cep())));
    }

    @Override
    public void salvar(Conversa conversa) {
        dataSource.salvar(new ConversaDTO(conversa.contato(),
                conversa.faltaMedicamento() ? null : conversa.medicamento().valor(),
                conversa.faltaCep() ? null : conversa.cep().digitos()));
    }

    @Override
    public void apagar(long contato) {
        dataSource.apagar(contato);
    }
}
