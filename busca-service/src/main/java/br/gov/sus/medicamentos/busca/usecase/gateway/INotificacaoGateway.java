package br.gov.sus.medicamentos.busca.usecase.gateway;

import br.gov.sus.medicamentos.busca.entity.InscricaoDeAviso;
import br.gov.sus.medicamentos.busca.entity.UnidadeDeSaude;

public interface INotificacaoGateway {
    void avisarQueChegou(InscricaoDeAviso inscricao, String descricao, UnidadeDeSaude unidade);
}
