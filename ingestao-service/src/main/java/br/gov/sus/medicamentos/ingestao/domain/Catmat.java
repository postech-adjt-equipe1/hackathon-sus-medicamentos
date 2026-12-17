package br.gov.sus.medicamentos.ingestao.domain;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Conversões de código CATMAT e de texto para busca. */
public final class Catmat {
    // BR0266863U0062INAT -> 266863; BR0355786-1 -> 355786 (BR + 7 dígitos + qualquer sufixo)
    private static final Pattern COM_UNIDADE = Pattern.compile("^BR(\\d{7})(?!\\d).*$", Pattern.CASE_INSENSITIVE);
    private static final Pattern SO_DIGITOS = Pattern.compile("^\\d+$");

    private Catmat() {}

    /** Código CATMAT numérico (sem zeros à esquerda), como usado no BPS; {@code null} se irreconhecível. */
    public static String base(String codigo) {
        if (codigo == null) return null;
        String c = codigo.trim();
        Matcher m = COM_UNIDADE.matcher(c);
        String digitos = m.matches() ? m.group(1) : (SO_DIGITOS.matcher(c).matches() ? c : null);
        if (digitos == null) return null;
        String semZeros = digitos.replaceFirst("^0+(?!$)", "");
        return semZeros;
    }

    public static String normalizar(String texto) {
        if (texto == null) return "";
        String s = Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        return s.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").trim();
    }
}
