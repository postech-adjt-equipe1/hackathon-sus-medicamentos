package br.gov.sus.medicamentos.events;

import java.time.Instant;
import java.util.UUID;

/**
 * Contrato do evento {@code estoque.item-voltou}. Publicado pelo estoque-service
 * (bloco da Fernanda) quando um item que estava zerado volta a ter saldo
 * numa unidade; consumido pelo bot do paciente (aviso "me avise quando chegar").
 */
public record ItemVoltouAoEstoque(
        UUID eventId,
        Instant ocorridoEm,
        long codigoCnes,
        int codigoMunicipio,
        String codigoCatmat,
        String descricaoProduto,
        double quantidade) {}
