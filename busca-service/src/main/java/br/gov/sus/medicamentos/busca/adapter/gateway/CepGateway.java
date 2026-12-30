package br.gov.sus.medicamentos.busca.adapter.gateway;

import br.gov.sus.medicamentos.busca.adapter.datasource.EnderecoDoCepDTO;
import br.gov.sus.medicamentos.busca.adapter.datasource.ICepDataSource;
import br.gov.sus.medicamentos.busca.entity.Cep;
import br.gov.sus.medicamentos.busca.entity.LocalDoPaciente;
import br.gov.sus.medicamentos.busca.usecase.gateway.ICepGateway;
import java.util.Optional;

public class CepGateway implements ICepGateway {

    private final ICepDataSource dataSource;

    public CepGateway(ICepDataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Optional<LocalDoPaciente> localizar(Cep cep) {
        return dataSource.buscar(cep.digitos()).flatMap(CepGateway::paraLocal);
    }

    private static Optional<LocalDoPaciente> paraLocal(EnderecoDoCepDTO e) {
        Integer municipio = e.codigoIbge() == null ? null : semDigitoVerificador(e.codigoIbge());
        var coordenada = Coordenadas.ouNull(e.latitude(), e.longitude());
        return municipio == null && coordenada == null
                ? Optional.empty()
                : Optional.of(LocalDoPaciente.create(municipio, coordenada));
    }

    private static Integer semDigitoVerificador(int codigoIbge) {
        return codigoIbge / 10;
    }
}
