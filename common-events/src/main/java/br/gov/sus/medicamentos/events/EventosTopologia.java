package br.gov.sus.medicamentos.events;

/** Nomes de exchange e routing keys compartilhados por todos os serviços. */
public final class EventosTopologia {
    public static final String EXCHANGE = "estoque.events";
    public static final String RK_ESTOQUE_ATUALIZADO = "estoque.atualizado";
    public static final String RK_ITEM_VOLTOU = "estoque.item-voltou";

    private EventosTopologia() {}
}
