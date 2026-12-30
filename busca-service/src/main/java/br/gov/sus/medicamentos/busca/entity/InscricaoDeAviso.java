package br.gov.sus.medicamentos.busca.entity;

public record InscricaoDeAviso(long contato, NomeDeMedicamento medicamento, LocalDoPaciente local) {

    public InscricaoDeAviso {
        if (medicamento == null || local == null) {
            throw new DadoInvalidoException("O aviso precisa do medicamento e do local do paciente");
        }
    }

    public boolean interessaSeChegarEm(UnidadeDeSaude unidade) {
        return unidade.atende(local);
    }
}
