package br.gov.sus.medicamentos.busca.usecase.exception;

public class PacienteInalcancavelException extends RuntimeException {
    public PacienteInalcancavelException() {
        super("O paciente bloqueou o bot");
    }
}
