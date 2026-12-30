package br.gov.sus.medicamentos.busca.usecase;

import br.gov.sus.medicamentos.busca.entity.Cep;
import br.gov.sus.medicamentos.busca.entity.InscricaoDeAviso;
import br.gov.sus.medicamentos.busca.entity.NomeDeMedicamento;
import br.gov.sus.medicamentos.busca.usecase.dto.InscricaoDTO;
import br.gov.sus.medicamentos.busca.usecase.gateway.ICepGateway;
import br.gov.sus.medicamentos.busca.usecase.gateway.IInscricaoGateway;
import br.gov.sus.medicamentos.busca.usecase.gateway.IUnidadeDeSaudeGateway;

public class InscreverParaAvisoUseCase {

    private final IInscricaoGateway inscricaoGateway;
    private final LocalizarPacienteUseCase localizarPaciente;

    private InscreverParaAvisoUseCase(IInscricaoGateway inscricaoGateway, LocalizarPacienteUseCase localizarPaciente) {
        this.inscricaoGateway = inscricaoGateway;
        this.localizarPaciente = localizarPaciente;
    }

    public static InscreverParaAvisoUseCase create(IInscricaoGateway inscricaoGateway, ICepGateway cepGateway,
                                                   IUnidadeDeSaudeGateway unidadeGateway) {
        return new InscreverParaAvisoUseCase(inscricaoGateway,
                LocalizarPacienteUseCase.create(cepGateway, unidadeGateway));
    }

    public InscricaoDeAviso run(InscricaoDTO dados) {
        var medicamento = new NomeDeMedicamento(dados.medicamento());
        var local = localizarPaciente.run(new Cep(dados.cep()));
        var inscricao = new InscricaoDeAviso(dados.contato(), medicamento, local);
        inscricaoGateway.salvar(inscricao);
        return inscricao;
    }
}
