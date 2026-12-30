package br.gov.sus.medicamentos.busca.entity;

public record NomeDeMedicamento(String valor) {

    private static final int MINIMO_DE_LETRAS = 3;
    private static final int MAXIMO_DE_LETRAS = 100;

    public NomeDeMedicamento {
        valor = valor == null ? "" : valor.trim();
        if (valor.length() < MINIMO_DE_LETRAS) {
            throw new DadoInvalidoException("Informe ao menos 3 letras do medicamento");
        }
        if (valor.length() > MAXIMO_DE_LETRAS) {
            throw new DadoInvalidoException("O nome do medicamento deve ter no máximo 100 letras");
        }
    }
}
