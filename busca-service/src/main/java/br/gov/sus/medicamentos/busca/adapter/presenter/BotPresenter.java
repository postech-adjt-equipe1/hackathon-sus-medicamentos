package br.gov.sus.medicamentos.busca.adapter.presenter;

import br.gov.sus.medicamentos.busca.entity.Conversa;
import br.gov.sus.medicamentos.busca.entity.Endereco;
import br.gov.sus.medicamentos.busca.entity.ItemDeEstoque;
import br.gov.sus.medicamentos.busca.entity.LocalDoPaciente;
import br.gov.sus.medicamentos.busca.entity.UnidadeDeSaude;
import br.gov.sus.medicamentos.busca.usecase.dto.ResultadoDaBusca;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class BotPresenter {

    private static final int MAXIMO_DE_UNIDADES = 5;
    private static final int MAXIMO_DE_ITENS = 3;
    private static final int TAMANHO_DA_DESCRICAO = 80;
    private static final Locale BRASIL = Locale.forLanguageTag("pt-BR");
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private BotPresenter() {}

    public static RespostaDoBotDTO ajuda() {
        return new RespostaDoBotDTO("""
                Olá! Eu mostro em quais unidades do SUS há um medicamento em estoque perto de você.

                Escreva o nome do medicamento e o seu CEP. Exemplo:
                tem amoxicilina perto do 90040-010?

                Guardo só o seu CEP e o último medicamento pesquisado. Para apagar, envie /apagar.""");
    }

    public static RespostaDoBotDTO pedirCep(Conversa conversa) {
        return new RespostaDoBotDTO("Qual é o seu CEP? Vou procurar %s nas unidades mais próximas."
                .formatted(conversa.medicamento().valor()));
    }

    public static RespostaDoBotDTO pedirMedicamento() {
        return new RespostaDoBotDTO("CEP anotado. Qual medicamento você procura?");
    }

    public static RespostaDoBotDTO dadosApagados() {
        return new RespostaDoBotDTO("Pronto, apaguei os seus dados.");
    }

    public static RespostaDoBotDTO erro(String mensagem) {
        return new RespostaDoBotDTO(mensagem + ".");
    }

    public static RespostaDoBotDTO resultado(Conversa conversa, ResultadoDaBusca resultado) {
        String medicamento = conversa.medicamento().valor();
        String cep = conversa.cep().formatado();
        if (resultado.unidades().isEmpty()) {
            return new RespostaDoBotDTO("""
                    Não encontrei %s em estoque perto do CEP %s.

                    Para usar outro CEP, é só enviar o número.""".formatted(medicamento, cep));
        }
        String unidades = resultado.unidades().stream().limit(MAXIMO_DE_UNIDADES)
                .map(u -> unidade(u, resultado.local())).collect(Collectors.joining("\n\n"));
        return new RespostaDoBotDTO("""
                Encontrei %s perto do CEP %s:

                %s

                A distância é aproximada e o estoque pode ter mudado. Confirme com a unidade antes de ir.
                Para usar outro CEP, é só enviar o número.""".formatted(medicamento, cep, unidades));
    }

    private static String unidade(UnidadeDeSaude u, LocalDoPaciente local) {
        var distancia = u.distanciaKmAte(local);
        var linhas = Stream.<String>builder()
                .add(u.nome() + (distancia.isPresent()
                        ? String.format(BRASIL, " (%.1f km)", distancia.getAsDouble()) : ""))
                .add(endereco(u.endereco()))
                .add(preenchido(u.telefone()) ? "Telefone: " + u.telefone() : "");
        u.itens().stream().limit(MAXIMO_DE_ITENS).map(BotPresenter::item).forEach(linhas::add);
        linhas.add("Estoque informado em " + DATA.format(u.dataColeta()));
        return linhas.build().filter(BotPresenter::preenchido).collect(Collectors.joining("\n"));
    }

    private static String endereco(Endereco e) {
        String cidade = juntar("/", e.municipio(), e.uf());
        return juntar(" - ", juntar(", ", e.logradouro(), e.numero()), e.bairro(), cidade);
    }

    private static String item(ItemDeEstoque item) {
        String descricao = item.descricao().length() <= TAMANHO_DA_DESCRICAO ? item.descricao()
                : item.descricao().substring(0, TAMANHO_DA_DESCRICAO) + "...";
        return "• %s: %s em estoque".formatted(descricao, quantidade(item.saldo()));
    }

    private static String quantidade(BigDecimal valor) {
        return valor.stripTrailingZeros().toPlainString().replace('.', ',');
    }

    private static String juntar(String separador, String... partes) {
        return Stream.of(partes).filter(Objects::nonNull).filter(p -> !p.isBlank())
                .collect(Collectors.joining(separador));
    }

    private static boolean preenchido(String texto) {
        return texto != null && !texto.isBlank();
    }
}
