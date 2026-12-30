package br.gov.sus.medicamentos.busca.adapter.datasource;

import java.math.BigDecimal;
import java.time.LocalDate;

public record LoteEmEstoqueDTO(long codigoCnes, String nome, String logradouro, String numero, String bairro,
                               String municipio, String uf, String telefone, int codigoMunicipio, Double latitude,
                               Double longitude, String codigoCatmat, String descricao, BigDecimal quantidade,
                               LocalDate dataValidade, LocalDate dataColeta) {}
