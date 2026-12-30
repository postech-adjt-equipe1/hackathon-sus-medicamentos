package br.gov.sus.medicamentos.busca.entity;

public class DadoInvalidoException extends IllegalArgumentException {
    public DadoInvalidoException(String mensagem) {
        super(mensagem);
    }
}
