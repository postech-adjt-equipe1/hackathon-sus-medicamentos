package br.gov.sus.medicamentos.busca.adapter.datasource;

public record UnidadeDTO(long codigoCnes, String nome, String logradouro, String numero, String bairro,
                         String municipio, String uf, String telefone, int codigoMunicipio, Double latitude,
                         Double longitude) {}
