package br.gov.sus.medicamentos.busca.entity;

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
}
