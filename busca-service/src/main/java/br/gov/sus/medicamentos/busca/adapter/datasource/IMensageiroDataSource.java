package br.gov.sus.medicamentos.busca.adapter.datasource;

public interface IMensageiroDataSource {
    void enviar(long chatId, String texto);
}
