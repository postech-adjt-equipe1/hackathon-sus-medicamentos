package br.gov.sus.medicamentos.busca.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ItemDeEstoque(String codigoCatmat, String descricao, List<Lote> lotes) {

    public ItemDeEstoque {
        lotes = List.copyOf(lotes);
    }

    public BigDecimal saldo() {
        return lotes.stream().map(Lote::quantidade).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public boolean temSaldo() {
        return saldo().signum() > 0;
    }

    ItemDeEstoque semVencidosEm(LocalDate dia) {
        return new ItemDeEstoque(codigoCatmat, descricao, lotes.stream().filter(l -> !l.vencidoEm(dia)).toList());
    }
}
