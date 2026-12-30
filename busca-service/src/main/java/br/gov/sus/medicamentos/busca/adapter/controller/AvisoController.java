package br.gov.sus.medicamentos.busca.adapter.controller;

import br.gov.sus.medicamentos.busca.adapter.datasource.IEstoqueDataSource;
import br.gov.sus.medicamentos.busca.adapter.datasource.IInscricaoDataSource;
import br.gov.sus.medicamentos.busca.adapter.datasource.IMensageiroDataSource;
import br.gov.sus.medicamentos.busca.adapter.gateway.InscricaoGateway;
import br.gov.sus.medicamentos.busca.adapter.gateway.NotificacaoGateway;
import br.gov.sus.medicamentos.busca.adapter.gateway.UnidadeDeSaudeGateway;
import br.gov.sus.medicamentos.busca.usecase.AvisarPacientesUseCase;
import br.gov.sus.medicamentos.busca.usecase.dto.ItemQueVoltouDTO;

public class AvisoController {

    private final AvisarPacientesUseCase avisarPacientes;

    private AvisoController(AvisarPacientesUseCase avisarPacientes) {
        this.avisarPacientes = avisarPacientes;
    }

    public static AvisoController create(IInscricaoDataSource inscricoes, IEstoqueDataSource estoque,
                                         IMensageiroDataSource mensageiro) {
        return new AvisoController(AvisarPacientesUseCase.create(new InscricaoGateway(inscricoes),
                new UnidadeDeSaudeGateway(estoque), new NotificacaoGateway(mensageiro)));
    }

    public void itemVoltou(long codigoCnes, String descricao, double quantidade) {
        avisarPacientes.run(new ItemQueVoltouDTO(codigoCnes, descricao, quantidade));
    }
}
