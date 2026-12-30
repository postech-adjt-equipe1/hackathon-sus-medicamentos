package br.gov.sus.medicamentos.busca.entity;

import java.time.LocalDate;
import java.util.List;
import java.util.OptionalDouble;

public final class UnidadeDeSaude {

    public static final int RAIO_DE_ATENDIMENTO_KM = 50;

    private final long codigoCnes;
    private final String nome;
    private final Endereco endereco;
    private final String telefone;
    private final int codigoMunicipio;
    private final Coordenada coordenada;
    private final LocalDate dataColeta;
    private final List<ItemDeEstoque> itens;

    private UnidadeDeSaude(long codigoCnes, String nome, Endereco endereco, String telefone, int codigoMunicipio,
                           Coordenada coordenada, LocalDate dataColeta, List<ItemDeEstoque> itens) {
        this.codigoCnes = codigoCnes;
        this.nome = nome;
        this.endereco = endereco;
        this.telefone = telefone;
        this.codigoMunicipio = codigoMunicipio;
        this.coordenada = coordenada;
        this.dataColeta = dataColeta;
        this.itens = List.copyOf(itens);
    }

    public static UnidadeDeSaude create(long codigoCnes, String nome, Endereco endereco, String telefone,
                                        int codigoMunicipio, Coordenada coordenada, LocalDate dataColeta,
                                        List<ItemDeEstoque> itens) {
        if (codigoCnes <= 0) throw new DadoInvalidoException("Unidade sem CNES identificado");
        return new UnidadeDeSaude(codigoCnes, nome, endereco, telefone, codigoMunicipio, coordenada, dataColeta, itens);
    }

    public UnidadeDeSaude comEstoqueValidoEm(LocalDate dia) {
        var validos = itens.stream().map(i -> i.semVencidosEm(dia)).filter(ItemDeEstoque::temSaldo).toList();
        return new UnidadeDeSaude(codigoCnes, nome, endereco, telefone, codigoMunicipio, coordenada, dataColeta, validos);
    }

    public boolean temEstoque() {
        return itens.stream().anyMatch(ItemDeEstoque::temSaldo);
    }

    public boolean atende(LocalDoPaciente local) {
        return Integer.valueOf(codigoMunicipio).equals(local.codigoMunicipio())
                || distanciaKmAte(local).orElse(Double.MAX_VALUE) <= RAIO_DE_ATENDIMENTO_KM;
    }

    public OptionalDouble distanciaKmAte(LocalDoPaciente local) {
        return coordenada == null || local.coordenada() == null
                ? OptionalDouble.empty()
                : OptionalDouble.of(coordenada.distanciaKmAte(local.coordenada()));
    }

    public long codigoCnes() { return codigoCnes; }
    public String nome() { return nome; }
    public Endereco endereco() { return endereco; }
    public String telefone() { return telefone; }
    public LocalDate dataColeta() { return dataColeta; }
    public List<ItemDeEstoque> itens() { return itens; }
}
