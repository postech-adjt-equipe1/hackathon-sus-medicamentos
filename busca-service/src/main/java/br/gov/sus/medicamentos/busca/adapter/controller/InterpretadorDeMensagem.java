package br.gov.sus.medicamentos.busca.adapter.controller;

import br.gov.sus.medicamentos.busca.usecase.dto.MensagemDTO;
import java.text.Normalizer;
import java.util.Arrays;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

final class InterpretadorDeMensagem {

    private static final Pattern CEP = Pattern.compile("(?<!\\d)\\d{2}\\.?\\d{3}[-\\s]?\\d{3}(?!\\d)");
    private static final Pattern LUGAR = Pattern.compile("(?iu)(?<!\\p{L})(perto|pr[oó]ximo|aqui|cep)(?!\\p{L}).*");
    private static final Pattern PONTUACAO = Pattern.compile("[?!;:\"]|[.,](?!\\d)");
    private static final Set<String> PALAVRAS_SEM_NOME_DE_REMEDIO = Set.of(
            "a", "achar", "acho", "aqui", "as", "boa", "bom", "cade", "centro", "cep", "comprimido", "comprimidos",
            "da", "de", "dia", "do", "e", "em", "encontrar", "encontro", "estou", "eu", "favor", "gostaria",
            "medicamento", "meu", "mim", "minha", "moro", "na", "no", "noite", "o", "obrigada", "obrigado", "oi",
            "ola", "onde", "os", "para", "perto", "por", "posso", "pra", "preciso", "procurando", "procuro",
            "proximo", "qual", "queria", "quero", "remedio", "saber", "se", "tarde", "tem", "tenho", "um", "uma",
            "voces");

    private InterpretadorDeMensagem() {}

    static MensagemDTO interpretar(long contato, String texto) {
        var cep = CEP.matcher(texto);
        boolean temCep = cep.find();
        if (!temCep && temNumeroSemLetras(texto)) return new MensagemDTO(contato, null, texto);
        return new MensagemDTO(contato, nomeDoMedicamento(temCep ? cep.replaceFirst(" ") : texto),
                temCep ? cep.group() : null);
    }

    private static boolean temNumeroSemLetras(String texto) {
        return texto.chars().anyMatch(Character::isDigit) && texto.chars().noneMatch(Character::isLetter);
    }

    private static String nomeDoMedicamento(String texto) {
        String frase = texto.replace('\n', ' ');
        String antesDoLugar = semPalavrasComuns(LUGAR.matcher(frase).replaceFirst(""));
        String nome = antesDoLugar.isBlank() ? semPalavrasComuns(frase) : antesDoLugar;
        return nome.isBlank() ? null : nome;
    }

    private static String semPalavrasComuns(String frase) {
        return Arrays.stream(PONTUACAO.matcher(frase).replaceAll(" ").trim().split("\\s+"))
                .filter(palavra -> !PALAVRAS_SEM_NOME_DE_REMEDIO.contains(semAcento(palavra)))
                .collect(Collectors.joining(" "));
    }

    private static String semAcento(String palavra) {
        return Normalizer.normalize(palavra.toLowerCase(), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }
}
