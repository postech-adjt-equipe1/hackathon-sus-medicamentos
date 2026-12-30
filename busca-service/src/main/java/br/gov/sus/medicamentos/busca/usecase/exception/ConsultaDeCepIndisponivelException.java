package br.gov.sus.medicamentos.busca.usecase.exception;

public class ConsultaDeCepIndisponivelException extends RuntimeException {
    public ConsultaDeCepIndisponivelException(Throwable causa) {
        super("Consulta de CEP indisponível, tente de novo", causa);
    }
}
