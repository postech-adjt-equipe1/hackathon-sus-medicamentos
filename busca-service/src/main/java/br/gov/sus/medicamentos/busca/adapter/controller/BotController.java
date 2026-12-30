package br.gov.sus.medicamentos.busca.adapter.controller;

import br.gov.sus.medicamentos.busca.adapter.datasource.ICepDataSource;
import br.gov.sus.medicamentos.busca.adapter.datasource.IConversaDataSource;
import br.gov.sus.medicamentos.busca.adapter.datasource.IEstoqueDataSource;
import br.gov.sus.medicamentos.busca.adapter.datasource.IInscricaoDataSource;
import br.gov.sus.medicamentos.busca.adapter.gateway.CepGateway;
import br.gov.sus.medicamentos.busca.adapter.gateway.ConversaGateway;
import br.gov.sus.medicamentos.busca.adapter.gateway.InscricaoGateway;
import br.gov.sus.medicamentos.busca.adapter.gateway.UnidadeDeSaudeGateway;
import br.gov.sus.medicamentos.busca.adapter.presenter.BotPresenter;
import br.gov.sus.medicamentos.busca.adapter.presenter.RespostaDoBotDTO;
import br.gov.sus.medicamentos.busca.entity.DadoInvalidoException;
import br.gov.sus.medicamentos.busca.usecase.ApagarDadosDoPacienteUseCase;
import br.gov.sus.medicamentos.busca.usecase.BuscarMedicamentoUseCase;
import br.gov.sus.medicamentos.busca.usecase.ContinuarConversaUseCase;
import br.gov.sus.medicamentos.busca.usecase.InscreverParaAvisoUseCase;
import br.gov.sus.medicamentos.busca.usecase.dto.BuscaDTO;
import br.gov.sus.medicamentos.busca.usecase.dto.InscricaoDTO;
import br.gov.sus.medicamentos.busca.usecase.dto.MensagemDTO;
import br.gov.sus.medicamentos.busca.usecase.exception.CepNaoEncontradoException;
import br.gov.sus.medicamentos.busca.usecase.exception.ConsultaDeCepIndisponivelException;
import java.time.Clock;

public class BotController {

    private final BuscarMedicamentoUseCase buscarMedicamento;
    private final ContinuarConversaUseCase continuarConversa;
    private final InscreverParaAvisoUseCase inscreverParaAviso;
    private final ApagarDadosDoPacienteUseCase apagarDados;

    private BotController(BuscarMedicamentoUseCase buscarMedicamento, ContinuarConversaUseCase continuarConversa,
                          InscreverParaAvisoUseCase inscreverParaAviso, ApagarDadosDoPacienteUseCase apagarDados) {
        this.buscarMedicamento = buscarMedicamento;
        this.continuarConversa = continuarConversa;
        this.inscreverParaAviso = inscreverParaAviso;
        this.apagarDados = apagarDados;
    }

    public static BotController create(IEstoqueDataSource estoque, ICepDataSource cep, IConversaDataSource conversas,
                                       IInscricaoDataSource inscricoes, Clock relogio) {
        var unidadeGateway = new UnidadeDeSaudeGateway(estoque);
        var cepGateway = new CepGateway(cep);
        var inscricaoGateway = new InscricaoGateway(inscricoes);
        var conversaGateway = new ConversaGateway(conversas);
        return new BotController(
                BuscarMedicamentoUseCase.create(unidadeGateway, cepGateway, relogio),
                ContinuarConversaUseCase.create(conversaGateway),
                InscreverParaAvisoUseCase.create(inscricaoGateway, cepGateway, unidadeGateway),
                ApagarDadosDoPacienteUseCase.create(conversaGateway, inscricaoGateway));
    }

    public RespostaDoBotDTO responder(long contato, String texto) {
        try {
            if (texto.startsWith("/apagar")) return apagar(contato);
            if (texto.startsWith(BotPresenter.COMANDO_AVISAR)) return avisar(contato, texto);
            if (texto.startsWith("/")) return BotPresenter.ajuda();
            return buscar(InterpretadorDeMensagem.interpretar(contato, texto));
        } catch (DadoInvalidoException | CepNaoEncontradoException | ConsultaDeCepIndisponivelException e) {
            return BotPresenter.erro(e.getMessage());
        }
    }

    private RespostaDoBotDTO buscar(MensagemDTO mensagem) {
        if (mensagem.medicamento() == null && mensagem.cep() == null) return BotPresenter.ajuda();
        var conversa = continuarConversa.run(mensagem);
        if (conversa.faltaMedicamento()) return BotPresenter.pedirMedicamento();
        if (conversa.faltaCep()) return BotPresenter.pedirCep(conversa);
        return BotPresenter.resultado(conversa, buscarMedicamento.run(
                new BuscaDTO(conversa.medicamento().valor(), conversa.cep().digitos())));
    }

    private RespostaDoBotDTO avisar(long contato, String texto) {
        String pedido = texto.substring(BotPresenter.COMANDO_AVISAR.length());
        var conversa = continuarConversa.run(InterpretadorDeMensagem.interpretar(contato, pedido));
        if (conversa.faltaMedicamento() || conversa.faltaCep()) return BotPresenter.pesquiseAntesDoAviso();
        return BotPresenter.avisoCriado(inscreverParaAviso.run(
                new InscricaoDTO(contato, conversa.medicamento().valor(), conversa.cep().digitos())));
    }

    private RespostaDoBotDTO apagar(long contato) {
        apagarDados.run(contato);
        return BotPresenter.dadosApagados();
    }
}
