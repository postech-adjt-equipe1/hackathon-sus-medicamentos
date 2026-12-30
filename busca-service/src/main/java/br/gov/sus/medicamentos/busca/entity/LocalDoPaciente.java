package br.gov.sus.medicamentos.busca.entity;

public record LocalDoPaciente(Integer codigoMunicipio, Coordenada coordenada) {

    public LocalDoPaciente {
        if (codigoMunicipio == null && coordenada == null) {
            throw new DadoInvalidoException("Local do paciente precisa de município ou coordenada");
        }
    }

    public static LocalDoPaciente create(Integer codigoMunicipio, Coordenada coordenada) {
        return new LocalDoPaciente(codigoMunicipio, coordenada);
    }
}
