package br.gov.sus.medicamentos.busca.adapter.presenter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record BuscaRespostaDTO(String origemDaPosicao, List<Unidade> unidades) {

    public record Unidade(long codigoCnes, String nome, String logradouro, String numero, String bairro,
                          String municipio, String uf, String telefone, Double distanciaKm, LocalDate dataColeta,
                          List<Item> itens) {}

    public record Item(String codigoCatmat, String descricao, BigDecimal quantidade) {}
}
