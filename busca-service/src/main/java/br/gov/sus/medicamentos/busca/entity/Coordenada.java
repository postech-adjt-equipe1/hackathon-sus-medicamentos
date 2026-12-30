package br.gov.sus.medicamentos.busca.entity;

import java.util.List;

public record Coordenada(double latitude, double longitude) {

    private static final double RAIO_DA_TERRA_KM = 6371;

    public Coordenada {
        if (!noBrasil(latitude, longitude)) throw new DadoInvalidoException("Coordenada fora do Brasil");
    }

    public static boolean noBrasil(double latitude, double longitude) {
        return latitude >= -34 && latitude <= 6 && longitude >= -74 && longitude <= -28;
    }

    public double distanciaKmAte(Coordenada outra) {
        double dLat = Math.toRadians(outra.latitude - latitude);
        double dLon = Math.toRadians(outra.longitude - longitude);
        double h = Math.pow(Math.sin(dLat / 2), 2)
                + Math.cos(Math.toRadians(latitude)) * Math.cos(Math.toRadians(outra.latitude))
                * Math.pow(Math.sin(dLon / 2), 2);
        return 2 * RAIO_DA_TERRA_KM * Math.asin(Math.sqrt(h));
    }

    public static Coordenada mediana(List<Coordenada> pontos) {
        if (pontos.isEmpty()) throw new DadoInvalidoException("Sem pontos para calcular a mediana");
        return new Coordenada(
                mediana(pontos.stream().mapToDouble(Coordenada::latitude).sorted().toArray()),
                mediana(pontos.stream().mapToDouble(Coordenada::longitude).sorted().toArray()));
    }

    private static double mediana(double[] ordenados) {
        int meio = ordenados.length / 2;
        return ordenados.length % 2 == 1 ? ordenados[meio] : (ordenados[meio - 1] + ordenados[meio]) / 2;
    }
}
