package br.gov.sus.medicamentos.busca.usecase.gateway;

import br.gov.sus.medicamentos.busca.entity.Conversa;
import java.util.Optional;

public interface IConversaGateway {

    Optional<Conversa> buscar(long contato);

    void salvar(Conversa conversa);

    void apagar(long contato);
}
