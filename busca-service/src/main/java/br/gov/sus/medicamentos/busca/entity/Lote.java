package br.gov.sus.medicamentos.busca.entity;

import java.math.BigDecimal;
import java.time.LocalDate;

public record Lote(BigDecimal quantidade, LocalDate validade) {

    public Lote {
        if (quantidade == null || quantidade.signum() < 0) {
            throw new DadoInvalidoException("Quantidade do lote não pode ser negativa");
        }
    }

    public boolean vencidoEm(LocalDate dia) {
        return validade != null && validade.isBefore(dia);
    }
}
