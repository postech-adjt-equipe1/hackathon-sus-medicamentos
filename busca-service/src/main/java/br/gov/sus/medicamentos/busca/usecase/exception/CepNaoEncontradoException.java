package br.gov.sus.medicamentos.busca.usecase.exception;

public class CepNaoEncontradoException extends RuntimeException {
    public CepNaoEncontradoException() {
        super("CEP não encontrado");
    }
}
