package br.gov.sus.medicamentos.busca.usecase.gateway;

import br.gov.sus.medicamentos.busca.entity.LocalDoPaciente;
import br.gov.sus.medicamentos.busca.entity.UnidadeDeSaude;
import java.util.List;

public interface IUnidadeDeSaudeGateway {
    List<UnidadeDeSaude> buscarComMedicamento(String medicamento, LocalDoPaciente local);
}
