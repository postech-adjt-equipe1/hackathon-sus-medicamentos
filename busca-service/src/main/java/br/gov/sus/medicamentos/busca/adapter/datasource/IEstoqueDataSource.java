package br.gov.sus.medicamentos.busca.adapter.datasource;

import java.util.List;

public interface IEstoqueDataSource {

    List<PosicaoDTO> buscarPosicoesPorPrefixoDeCep(String prefixo);

    List<LoteEmEstoqueDTO> buscarLotes(String medicamento, Integer codigoMunicipio, Double latitude, Double longitude,
                                       int raioKm);
}
