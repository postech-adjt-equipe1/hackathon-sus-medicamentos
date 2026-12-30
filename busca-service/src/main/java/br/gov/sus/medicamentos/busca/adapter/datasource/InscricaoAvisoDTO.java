package br.gov.sus.medicamentos.busca.adapter.datasource;

public record InscricaoAvisoDTO(long chatId, String medicamento, Integer codigoMunicipio, Double latitude,
                                Double longitude) {}
