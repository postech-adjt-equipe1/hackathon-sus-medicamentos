package br.gov.sus.medicamentos.ingestao.domain;

import java.util.Collections;
import java.util.List;

public final class Estatistica {
    private Estatistica() {}

    public static double mediana(List<Double> valores) {
        if (valores.isEmpty()) throw new IllegalArgumentException("lista vazia");
        var v = new java.util.ArrayList<>(valores);
        Collections.sort(v);
        int n = v.size();
        return n % 2 == 1 ? v.get(n / 2) : (v.get(n / 2 - 1) + v.get(n / 2)) / 2.0;
    }
}
