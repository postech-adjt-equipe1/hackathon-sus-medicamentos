package br.gov.sus.medicamentos.busca.entity;

public record Conversa(long contato, NomeDeMedicamento medicamento, Cep cep) {

    public static Conversa nova(long contato) {
        return new Conversa(contato, null, null);
    }

    public Conversa atualizadaCom(NomeDeMedicamento novoMedicamento, Cep novoCep) {
        return new Conversa(contato, novoMedicamento == null ? medicamento : novoMedicamento,
                novoCep == null ? cep : novoCep);
    }

    public boolean faltaMedicamento() {
        return medicamento == null;
    }

    public boolean faltaCep() {
        return cep == null;
    }
}
