package br.gov.sus.medicamentos.busca.adapter.presenter;

import br.gov.sus.medicamentos.busca.entity.LocalDoPaciente;
import br.gov.sus.medicamentos.busca.entity.UnidadeDeSaude;
import br.gov.sus.medicamentos.busca.usecase.dto.ResultadoDaBusca;

public final class BuscaPresenter {

    private BuscaPresenter() {}

    public static BuscaRespostaDTO toDTO(ResultadoDaBusca resultado) {
        return new BuscaRespostaDTO(resultado.local().origem().name(),
                resultado.unidades().stream().map(u -> toDTO(u, resultado.local())).toList());
    }

    private static BuscaRespostaDTO.Unidade toDTO(UnidadeDeSaude u, LocalDoPaciente local) {
        var e = u.endereco();
        var distancia = u.distanciaKmAte(local);
        return new BuscaRespostaDTO.Unidade(u.codigoCnes(), u.nome(), e.logradouro(), e.numero(), e.bairro(),
                e.municipio(), e.uf(), u.telefone(),
                distancia.isPresent() ? Math.round(distancia.getAsDouble() * 10) / 10.0 : null, u.dataColeta(),
                u.itens().stream()
                        .map(i -> new BuscaRespostaDTO.Item(i.codigoCatmat(), i.descricao(), i.saldo())).toList());
    }
}
