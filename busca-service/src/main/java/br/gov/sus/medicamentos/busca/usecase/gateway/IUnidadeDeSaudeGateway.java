package br.gov.sus.medicamentos.busca.usecase.gateway;

import br.gov.sus.medicamentos.busca.entity.Cep;
import br.gov.sus.medicamentos.busca.entity.Coordenada;
import br.gov.sus.medicamentos.busca.entity.LocalDoPaciente;
import br.gov.sus.medicamentos.busca.entity.UnidadeDeSaude;
import java.util.List;
import java.util.Optional;

public interface IUnidadeDeSaudeGateway {
    List<Coordenada> buscarPosicoesNaRegiao(Cep cep);

    Optional<UnidadeDeSaude> buscarPorCnes(long codigoCnes);

    List<UnidadeDeSaude> buscarComMedicamento(String medicamento, LocalDoPaciente local);
}
