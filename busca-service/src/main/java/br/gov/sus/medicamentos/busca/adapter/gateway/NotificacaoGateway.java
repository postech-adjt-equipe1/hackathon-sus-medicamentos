package br.gov.sus.medicamentos.busca.adapter.gateway;

import br.gov.sus.medicamentos.busca.adapter.datasource.IMensageiroDataSource;
import br.gov.sus.medicamentos.busca.adapter.presenter.BotPresenter;
import br.gov.sus.medicamentos.busca.entity.InscricaoDeAviso;
import br.gov.sus.medicamentos.busca.entity.UnidadeDeSaude;
import br.gov.sus.medicamentos.busca.usecase.gateway.INotificacaoGateway;

public class NotificacaoGateway implements INotificacaoGateway {

    private final IMensageiroDataSource mensageiro;

    public NotificacaoGateway(IMensageiroDataSource mensageiro) {
        this.mensageiro = mensageiro;
    }

    @Override
    public void avisarQueChegou(InscricaoDeAviso inscricao, String descricao, UnidadeDeSaude unidade) {
        mensageiro.enviar(inscricao.contato(), BotPresenter.chegou(inscricao, descricao, unidade));
    }
}
