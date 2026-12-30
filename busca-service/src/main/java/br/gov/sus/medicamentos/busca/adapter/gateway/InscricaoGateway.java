package br.gov.sus.medicamentos.busca.adapter.gateway;

import br.gov.sus.medicamentos.busca.adapter.datasource.IInscricaoDataSource;
import br.gov.sus.medicamentos.busca.adapter.datasource.InscricaoAvisoDTO;
import br.gov.sus.medicamentos.busca.entity.InscricaoDeAviso;
import br.gov.sus.medicamentos.busca.entity.LocalDoPaciente;
import br.gov.sus.medicamentos.busca.entity.NomeDeMedicamento;
import br.gov.sus.medicamentos.busca.usecase.gateway.IInscricaoGateway;
import java.util.List;

public class InscricaoGateway implements IInscricaoGateway {

    private final IInscricaoDataSource dataSource;

    public InscricaoGateway(IInscricaoDataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void salvar(InscricaoDeAviso inscricao) {
        var local = inscricao.local();
        var c = local.coordenada();
        dataSource.salvar(new InscricaoAvisoDTO(inscricao.contato(), inscricao.medicamento().valor(),
                local.codigoMunicipio(), c == null ? null : c.latitude(), c == null ? null : c.longitude()));
    }

    @Override
    public List<InscricaoDeAviso> buscarPorDescricaoDoMedicamento(String descricao) {
        return dataSource.buscarPorDescricaoDoMedicamento(descricao).stream()
                .map(i -> new InscricaoDeAviso(i.chatId(), new NomeDeMedicamento(i.medicamento()),
                        LocalDoPaciente.create(i.codigoMunicipio(), Coordenadas.ouNull(i.latitude(), i.longitude()))))
                .toList();
    }

    @Override
    public void remover(InscricaoDeAviso inscricao) {
        dataSource.remover(inscricao.contato(), inscricao.medicamento().valor());
    }

    @Override
    public void removerTodasDoPaciente(long contato) {
        dataSource.removerTodasDoChat(contato);
    }
}
