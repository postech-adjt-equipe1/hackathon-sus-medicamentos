package br.gov.sus.medicamentos.busca.adapter.presenter;

import br.gov.sus.medicamentos.busca.adapter.presenter.RespostaDoBotDTO.Botao;
import br.gov.sus.medicamentos.busca.entity.Conversa;
import br.gov.sus.medicamentos.busca.entity.Endereco;
import br.gov.sus.medicamentos.busca.entity.InscricaoDeAviso;
import br.gov.sus.medicamentos.busca.entity.ItemDeEstoque;
import br.gov.sus.medicamentos.busca.entity.LocalDoPaciente;
import br.gov.sus.medicamentos.busca.entity.UnidadeDeSaude;
import br.gov.sus.medicamentos.busca.usecase.dto.ResultadoDaBusca;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class BotPresenter {

    public static final String COMANDO_AVISAR = "/avisar";

    private static final int LIMITE_DO_BOTAO_EM_BYTES = 64;
    private static final int MAXIMO_DE_UNIDADES = 5;
    private static final int MAXIMO_DE_ITENS = 3;
    private static final int TAMANHO_DA_DESCRICAO = 80;
    private static final Locale BRASIL = Locale.forLanguageTag("pt-BR");
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private BotPresenter() {}

    public static RespostaDoBotDTO ajuda() {
        return RespostaDoBotDTO.semBotao("""
                Olá! Eu mostro em quais unidades do SUS há um medicamento em estoque perto de você.

                Escreva o nome do medicamento e o seu CEP. Exemplo:
                tem amoxicilina perto do 90040-010?

                Se não houver estoque, envie /avisar e eu escrevo quando o medicamento chegar.

                Guardo só o seu CEP, o último medicamento pesquisado e os seus avisos. Para apagar tudo, envie /apagar.""");
    }

    public static RespostaDoBotDTO pedirCep(Conversa conversa) {
        return RespostaDoBotDTO.semBotao("Qual é o seu CEP? Vou procurar %s nas unidades mais próximas."
                .formatted(conversa.medicamento().valor()));
    }

    public static RespostaDoBotDTO pedirMedicamento() {
        return RespostaDoBotDTO.semBotao("CEP anotado. Qual medicamento você procura?");
    }

    public static RespostaDoBotDTO dadosApagados() {
        return RespostaDoBotDTO.semBotao("Pronto, apaguei os seus dados e cancelei os seus avisos.");
    }

    public static RespostaDoBotDTO erro(String mensagem) {
        return RespostaDoBotDTO.semBotao(mensagem + ".");
    }

    public static RespostaDoBotDTO resultado(Conversa conversa, ResultadoDaBusca resultado) {
        String medicamento = conversa.medicamento().valor();
        String cep = conversa.cep().formatado();
        if (resultado.unidades().isEmpty()) {
            return new RespostaDoBotDTO("""
                    Não encontrei %s em estoque perto do CEP %s.

                    Toque no botão para eu avisar quando chegar. Para usar outro CEP, é só enviar o número."""
                    .formatted(medicamento, cep), new Botao("Me avise quando chegar", comandoDeAviso(medicamento)));
        }
        String unidades = resultado.unidades().stream().limit(MAXIMO_DE_UNIDADES)
                .map(u -> unidade(u, resultado.local())).collect(Collectors.joining("\n\n"));
        return RespostaDoBotDTO.semBotao("""
                Encontrei %s perto do CEP %s:

                %s

                A distância é aproximada e o estoque pode ter mudado. Confirme com a unidade antes de ir.
                Para usar outro CEP, é só enviar o número.""".formatted(medicamento, cep, unidades));
    }

    public static RespostaDoBotDTO avisoCriado(InscricaoDeAviso inscricao) {
        return RespostaDoBotDTO.semBotao("Combinado! Escrevo aqui quando %s chegar a uma unidade perto de você."
                .formatted(inscricao.medicamento().valor()));
    }

    public static RespostaDoBotDTO pesquiseAntesDoAviso() {
        return RespostaDoBotDTO.semBotao("""
                Preciso do medicamento e do seu CEP para avisar. Exemplo:
                /avisar amoxicilina 90040-010""");
    }

    public static String chegou(InscricaoDeAviso inscricao, String descricao, UnidadeDeSaude unidade) {
        return """
                Chegou! %s voltou ao estoque:

                %s

                Confirme com a unidade antes de ir. Este aviso foi encerrado; para receber outro, envie /avisar %s."""
                .formatted(descricao, identificacao(unidade, inscricao.local()), inscricao.medicamento().valor());
    }

    private static String comandoDeAviso(String medicamento) {
        String comando = COMANDO_AVISAR + " " + medicamento;
        return comando.getBytes(StandardCharsets.UTF_8).length <= LIMITE_DO_BOTAO_EM_BYTES ? comando : COMANDO_AVISAR;
    }

    private static String unidade(UnidadeDeSaude u, LocalDoPaciente local) {
        String itens = u.itens().stream().limit(MAXIMO_DE_ITENS).map(BotPresenter::item)
                .collect(Collectors.joining("\n"));
        return juntar("\n", identificacao(u, local), itens, "Estoque informado em " + DATA.format(u.dataColeta()));
    }

    private static String identificacao(UnidadeDeSaude u, LocalDoPaciente local) {
        var distancia = u.distanciaKmAte(local);
        return juntar("\n",
                u.nome() + (distancia.isPresent() ? String.format(BRASIL, " (%.1f km)", distancia.getAsDouble()) : ""),
                endereco(u.endereco()),
                u.telefone() == null || u.telefone().isBlank() ? null : "Telefone: " + u.telefone());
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
}
