package br.gov.sus.medicamentos.busca.infrastructure.rest;

import br.gov.sus.medicamentos.busca.entity.DadoInvalidoException;
import br.gov.sus.medicamentos.busca.usecase.exception.CepNaoEncontradoException;
import br.gov.sus.medicamentos.busca.usecase.exception.ConsultaDeCepIndisponivelException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ErrosRestHandler {

    @ExceptionHandler
    ProblemDetail dadoInvalido(DadoInvalidoException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler
    ProblemDetail cepNaoEncontrado(CepNaoEncontradoException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler
    ProblemDetail cepIndisponivel(ConsultaDeCepIndisponivelException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, e.getMessage());
    }
}
