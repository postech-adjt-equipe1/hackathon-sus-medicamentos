package br.gov.sus.medicamentos.busca.usecase.exception;

public class AvisoNaoEnviadoException extends RuntimeException {
    public AvisoNaoEnviadoException(String mensagem) {
        super(mensagem);
    }
}
