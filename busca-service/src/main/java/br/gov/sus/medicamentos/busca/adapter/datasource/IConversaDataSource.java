package br.gov.sus.medicamentos.busca.adapter.datasource;

import java.util.Optional;

public interface IConversaDataSource {

    Optional<ConversaDTO> buscar(long chatId);

    void salvar(ConversaDTO conversa);

    void apagar(long chatId);
}
