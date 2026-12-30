package br.gov.sus.medicamentos.busca.adapter.gateway;

import br.gov.sus.medicamentos.busca.entity.Coordenada;

final class Coordenadas {

    private Coordenadas() {}

    static Coordenada ouNull(Double latitude, Double longitude) {
        return latitude == null || longitude == null || !Coordenada.noBrasil(latitude, longitude)
                ? null : new Coordenada(latitude, longitude);
    }
}
