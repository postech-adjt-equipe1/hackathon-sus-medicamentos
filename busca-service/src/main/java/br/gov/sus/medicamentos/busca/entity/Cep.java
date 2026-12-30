package br.gov.sus.medicamentos.busca.entity;

public record Cep(String digitos) {

    public Cep {
        digitos = digitos == null ? "" : digitos.replaceAll("[\\s.-]", "");
        if (!digitos.matches("[0-9]{8}")) throw new DadoInvalidoException("CEP deve ter 8 dígitos");
    }

    public String regiao() {
        return digitos.substring(0, 5);
    }

    public String formatado() {
        return digitos.substring(0, 5) + "-" + digitos.substring(5);
    }
}
