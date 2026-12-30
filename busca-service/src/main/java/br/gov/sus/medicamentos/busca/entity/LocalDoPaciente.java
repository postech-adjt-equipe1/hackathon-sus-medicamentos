package br.gov.sus.medicamentos.busca.entity;

import java.util.List;

public final class LocalDoPaciente {

    public enum Origem { REGIAO_DO_CEP, SERVICO_DE_CEP, INDISPONIVEL }

    private static final int MINIMO_DE_UNIDADES_NA_REGIAO = 3;

    private final Integer codigoMunicipio;
    private final Coordenada coordenada;
    private final Origem origem;

    private LocalDoPaciente(Integer codigoMunicipio, Coordenada coordenada, Origem origem) {
        this.codigoMunicipio = codigoMunicipio;
        this.coordenada = coordenada;
        this.origem = origem;
    }

    public static LocalDoPaciente create(Integer codigoMunicipio, Coordenada coordenada) {
        if (codigoMunicipio == null && coordenada == null) {
            throw new DadoInvalidoException("Local do paciente precisa de município ou coordenada");
        }
        return new LocalDoPaciente(codigoMunicipio, coordenada,
                coordenada == null ? Origem.INDISPONIVEL : Origem.SERVICO_DE_CEP);
    }

    public LocalDoPaciente refinadoCom(List<Coordenada> unidadesDaRegiao) {
        return unidadesDaRegiao.size() < MINIMO_DE_UNIDADES_NA_REGIAO ? this
                : new LocalDoPaciente(codigoMunicipio, Coordenada.mediana(unidadesDaRegiao), Origem.REGIAO_DO_CEP);
    }

    public Integer codigoMunicipio() { return codigoMunicipio; }
    public Coordenada coordenada() { return coordenada; }
    public Origem origem() { return origem; }
}
