package br.gov.sus.medicamentos.busca.adapter.datasource;

import java.util.Optional;

public interface ICepDataSource {
    Optional<EnderecoDoCepDTO> buscar(String cep);
}
