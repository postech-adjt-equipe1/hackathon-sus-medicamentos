package br.gov.sus.medicamentos.busca.usecase;

import br.gov.sus.medicamentos.busca.entity.InscricaoDeAviso;
import br.gov.sus.medicamentos.busca.entity.UnidadeDeSaude;
import br.gov.sus.medicamentos.busca.usecase.dto.ItemQueVoltouDTO;
import br.gov.sus.medicamentos.busca.usecase.exception.AvisoNaoEnviadoException;
import br.gov.sus.medicamentos.busca.usecase.exception.PacienteInalcancavelException;
import br.gov.sus.medicamentos.busca.usecase.gateway.IInscricaoGateway;
import br.gov.sus.medicamentos.busca.usecase.gateway.INotificacaoGateway;
import br.gov.sus.medicamentos.busca.usecase.gateway.IUnidadeDeSaudeGateway;

public class AvisarPacientesUseCase {

    private final IInscricaoGateway inscricaoGateway;
    private final IUnidadeDeSaudeGateway unidadeGateway;
    private final INotificacaoGateway notificacaoGateway;

    private AvisarPacientesUseCase(IInscricaoGateway inscricaoGateway, IUnidadeDeSaudeGateway unidadeGateway,
                                   INotificacaoGateway notificacaoGateway) {
        this.inscricaoGateway = inscricaoGateway;
        this.unidadeGateway = unidadeGateway;
        this.notificacaoGateway = notificacaoGateway;
    }

    public static AvisarPacientesUseCase create(IInscricaoGateway inscricaoGateway,
                                                IUnidadeDeSaudeGateway unidadeGateway,
                                                INotificacaoGateway notificacaoGateway) {
        return new AvisarPacientesUseCase(inscricaoGateway, unidadeGateway, notificacaoGateway);
    }

    public void run(ItemQueVoltouDTO item) {
        if (item.quantidade() <= 0) return;
        unidadeGateway.buscarPorCnes(item.codigoCnes()).ifPresent(unidade -> avisarInteressados(item, unidade));
    }

    private void avisarInteressados(ItemQueVoltouDTO item, UnidadeDeSaude unidade) {
        long naoEnviados = inscricaoGateway.buscarPorDescricaoDoMedicamento(item.descricao()).stream()
                .filter(inscricao -> inscricao.interessaSeChegarEm(unidade))
                .filter(inscricao -> !avisouOuDescartou(inscricao, item.descricao(), unidade))
                .count();
        if (naoEnviados > 0) throw new AvisoNaoEnviadoException(naoEnviados + " aviso(s) não enviado(s)");
    }

    private boolean avisouOuDescartou(InscricaoDeAviso inscricao, String descricao, UnidadeDeSaude unidade) {
        try {
            notificacaoGateway.avisarQueChegou(inscricao, descricao, unidade);
        } catch (AvisoNaoEnviadoException e) {
            return false;
        } catch (PacienteInalcancavelException e) {
            inscricaoGateway.removerTodasDoPaciente(inscricao.contato());
            return true;
        }
        inscricaoGateway.remover(inscricao);
        return true;
    }
}
