package br.gov.sus.medicamentos.busca.adapter.datasource;

import java.util.List;

public interface IInscricaoDataSource {

    void salvar(InscricaoAvisoDTO inscricao);

    List<InscricaoAvisoDTO> buscarPorDescricaoDoMedicamento(String descricao);

    void remover(long chatId, String medicamento);

    void removerTodasDoChat(long chatId);
}
