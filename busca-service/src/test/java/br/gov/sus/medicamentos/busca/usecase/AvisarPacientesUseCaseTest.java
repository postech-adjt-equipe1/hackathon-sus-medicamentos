package br.gov.sus.medicamentos.busca.usecase;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import br.gov.sus.medicamentos.busca.entity.Coordenada;
import br.gov.sus.medicamentos.busca.entity.DadoInvalidoException;
import br.gov.sus.medicamentos.busca.entity.Endereco;
import br.gov.sus.medicamentos.busca.entity.InscricaoDeAviso;
import br.gov.sus.medicamentos.busca.entity.LocalDoPaciente;
import br.gov.sus.medicamentos.busca.entity.NomeDeMedicamento;
import br.gov.sus.medicamentos.busca.entity.UnidadeDeSaude;
import br.gov.sus.medicamentos.busca.usecase.dto.ItemQueVoltouDTO;
import br.gov.sus.medicamentos.busca.usecase.exception.AvisoNaoEnviadoException;
import br.gov.sus.medicamentos.busca.usecase.exception.PacienteInalcancavelException;
import br.gov.sus.medicamentos.busca.usecase.gateway.IInscricaoGateway;
import br.gov.sus.medicamentos.busca.usecase.gateway.INotificacaoGateway;
import br.gov.sus.medicamentos.busca.usecase.gateway.IUnidadeDeSaudeGateway;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AvisarPacientesUseCaseTest {

    private static final String AMOXICILINA = "AMOXICILINA 500 MG";
    private static final int PORTO_ALEGRE = 431490;
    private static final int RECIFE = 261160;

    private final IInscricaoGateway inscricoes = mock(IInscricaoGateway.class);
    private final IUnidadeDeSaudeGateway unidades = mock(IUnidadeDeSaudeGateway.class);
    private final INotificacaoGateway notificacao = mock(INotificacaoGateway.class);
    private final AvisarPacientesUseCase avisar = AvisarPacientesUseCase.create(inscricoes, unidades, notificacao);

    private final InscricaoDeAviso ana = inscricao(1, PORTO_ALEGRE);
    private final InscricaoDeAviso bia = inscricao(2, PORTO_ALEGRE);
    private final InscricaoDeAviso deRecife = inscricao(3, RECIFE);

    @BeforeEach
    void amoxicilinaVoltouEmPortoAlegre() {
        when(unidades.buscarPorCnes(10)).thenReturn(Optional.of(UnidadeDeSaude.create(10, "UBS",
                new Endereco(null, null, null, null, null), null, PORTO_ALEGRE, new Coordenada(-30, -51), null, List.of())));
        when(inscricoes.buscarPorDescricaoDoMedicamento(AMOXICILINA)).thenReturn(List.of(ana, bia, deRecife));
    }

    @Test
    @DisplayName("Avisa uma vez quem está perto e encerra a inscrição")
    void avisaQuemEstaPerto() {
        avisar.run(new ItemQueVoltouDTO(10, AMOXICILINA, 5));

        verify(notificacao).avisarQueChegou(eq(ana), eq(AMOXICILINA), any());
        verify(notificacao).avisarQueChegou(eq(bia), eq(AMOXICILINA), any());
        verifyNoMoreInteractions(notificacao);
        verify(inscricoes).remover(ana);
        verify(inscricoes).remover(bia);
        verify(inscricoes, never()).remover(deRecife);
    }

    @Test
    @DisplayName("Falha com um paciente não impede os outros e mantém a inscrição para nova tentativa")
    void falhaParcial() {
        doThrow(new AvisoNaoEnviadoException("fora do ar")).when(notificacao).avisarQueChegou(eq(ana), any(), any());

        assertThrows(AvisoNaoEnviadoException.class, () -> avisar.run(new ItemQueVoltouDTO(10, AMOXICILINA, 5)));

        verify(inscricoes, never()).remover(ana);
        verify(inscricoes).remover(bia);
    }

    @Test
    @DisplayName("Quem bloqueou o bot tem as inscrições removidas")
    void pacienteBloqueouOBot() {
        doThrow(new PacienteInalcancavelException()).when(notificacao).avisarQueChegou(eq(ana), any(), any());

        avisar.run(new ItemQueVoltouDTO(10, AMOXICILINA, 5));

        verify(inscricoes).removerTodasDoPaciente(1);
        verify(inscricoes).remover(bia);
    }

    @Test
    @DisplayName("Ignora evento sem saldo ou de unidade desconhecida")
    void ignora() {
        avisar.run(new ItemQueVoltouDTO(10, AMOXICILINA, 0));
        avisar.run(new ItemQueVoltouDTO(99, AMOXICILINA, 5));
        verifyNoInteractions(notificacao);
    }

    @Test
    @DisplayName("Não existe inscrição sem medicamento ou sem local")
    void inscricaoIncompleta() {
        assertThrows(DadoInvalidoException.class,
                () -> new InscricaoDeAviso(1, new NomeDeMedicamento("amoxicilina"), null));
        assertThrows(DadoInvalidoException.class,
                () -> new InscricaoDeAviso(1, null, LocalDoPaciente.create(RECIFE, null)));
        assertThrows(DadoInvalidoException.class, () -> new NomeDeMedicamento("a".repeat(101)));
    }

    private static InscricaoDeAviso inscricao(long contato, int municipio) {
        return new InscricaoDeAviso(contato, new NomeDeMedicamento("amoxicilina"),
                LocalDoPaciente.create(municipio, null));
    }
}
