package br.gov.sus.medicamentos.busca.usecase.gateway;

import br.gov.sus.medicamentos.busca.entity.InscricaoDeAviso;
import java.util.List;

public interface IInscricaoGateway {

    void salvar(InscricaoDeAviso inscricao);

    List<InscricaoDeAviso> buscarPorDescricaoDoMedicamento(String descricao);

    void remover(InscricaoDeAviso inscricao);

    void removerTodasDoPaciente(long contato);
}
