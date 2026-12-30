package br.gov.sus.medicamentos.busca.adapter.presenter;

public record RespostaDoBotDTO(String texto, Botao botao) {

    public record Botao(String rotulo, String comando) {}

    static RespostaDoBotDTO semBotao(String texto) {
        return new RespostaDoBotDTO(texto, null);
    }
}
