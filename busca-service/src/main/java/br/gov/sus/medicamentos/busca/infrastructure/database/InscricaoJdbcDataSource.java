package br.gov.sus.medicamentos.busca.infrastructure.database;

import br.gov.sus.medicamentos.busca.adapter.datasource.IInscricaoDataSource;
import br.gov.sus.medicamentos.busca.adapter.datasource.InscricaoAvisoDTO;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class InscricaoJdbcDataSource implements IInscricaoDataSource {

    private final JdbcClient jdbc;

    public InscricaoJdbcDataSource(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void salvar(InscricaoAvisoDTO inscricao) {
        jdbc.sql("""
                INSERT INTO inscricao_aviso (chat_id, medicamento, codigo_municipio, latitude, longitude)
                VALUES (:chatId, :medicamento, :codigoMunicipio, :latitude, :longitude)
                ON CONFLICT (chat_id, lower(medicamento)) DO UPDATE
                SET codigo_municipio = excluded.codigo_municipio, latitude = excluded.latitude,
                    longitude = excluded.longitude
                """)
                .paramSource(inscricao).update();
    }

    @Override
    public List<InscricaoAvisoDTO> buscarPorDescricaoDoMedicamento(String descricao) {
        return jdbc.sql("""
                SELECT chat_id, medicamento, codigo_municipio, latitude, longitude FROM inscricao_aviso
                WHERE lower(f_unaccent(medicamento)) <% lower(f_unaccent(:descricao)) ORDER BY criada_em, id
                """)
                .param("descricao", descricao).query(InscricaoAvisoDTO.class).list();
    }

    @Override
    public void remover(long chatId, String medicamento) {
        jdbc.sql("DELETE FROM inscricao_aviso WHERE chat_id = ? AND medicamento = ?")
                .param(chatId).param(medicamento).update();
    }

    @Override
    public void removerTodasDoChat(long chatId) {
        jdbc.sql("DELETE FROM inscricao_aviso WHERE chat_id = ?").param(chatId).update();
    }
}
