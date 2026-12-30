package br.gov.sus.medicamentos.events;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Publicado pelo ingestao-service (routing key {@code estoque.atualizado}) a cada
 * combinação unidade (CNES) + medicamento (CATMAT) cujo estoque mudou na coleta diária.
 *
 * @param quantidadeAnterior total na coleta anterior; {@code null} se o item é novo
 */
public record EstoqueAtualizado(
        UUID eventId,
        Instant ocorridoEm,
        LocalDate dataColeta,
        long codigoCnes,
        int codigoMunicipio,
        String codigoCatmat,
        String descricaoProduto,
        double quantidadeTotal,
        Double quantidadeAnterior,
        List<Lote> lotes) {

    /** @param vencido {@code true} se a validade é anterior à data da coleta */
    public record Lote(String numeroLote, double quantidade, LocalDate dataValidade, boolean vencido) {}
}
