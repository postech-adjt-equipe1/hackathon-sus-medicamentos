package br.gov.sus.medicamentos.busca.infrastructure.database;

import br.gov.sus.medicamentos.busca.adapter.datasource.ConversaDTO;
import br.gov.sus.medicamentos.busca.adapter.datasource.IConversaDataSource;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class ConversaJdbcDataSource implements IConversaDataSource {

    private final JdbcClient jdbc;

    public ConversaJdbcDataSource(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<ConversaDTO> buscar(long chatId) {
        return jdbc.sql("SELECT chat_id, medicamento, cep FROM conversa WHERE chat_id = ?")
                .param(chatId).query(ConversaDTO.class).optional();
    }

    @Override
    public void salvar(ConversaDTO conversa) {
        jdbc.sql("""
                INSERT INTO conversa (chat_id, medicamento, cep) VALUES (:chatId, :medicamento, :cep)
                ON CONFLICT (chat_id) DO UPDATE
                SET medicamento = excluded.medicamento, cep = excluded.cep, atualizada_em = now()
                """)
                .paramSource(conversa).update();
    }

    @Override
    public void apagar(long chatId) {
        jdbc.sql("DELETE FROM conversa WHERE chat_id = ?").param(chatId).update();
    }
}
