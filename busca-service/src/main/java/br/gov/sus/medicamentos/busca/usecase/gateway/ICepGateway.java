package br.gov.sus.medicamentos.busca.usecase.gateway;

import br.gov.sus.medicamentos.busca.entity.Cep;
import br.gov.sus.medicamentos.busca.entity.LocalDoPaciente;
import java.util.Optional;

public interface ICepGateway {
    Optional<LocalDoPaciente> localizar(Cep cep);
}
