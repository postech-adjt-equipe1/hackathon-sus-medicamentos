package br.gov.sus.medicamentos.busca.adapter.datasource;

import java.util.List;
import java.util.Optional;

public interface IEstoqueDataSource {

    List<PosicaoDTO> buscarPosicoesPorPrefixoDeCep(String prefixo);

    Optional<UnidadeDTO> buscarUnidade(long codigoCnes);

    List<LoteEmEstoqueDTO> buscarLotes(String medicamento, Integer codigoMunicipio, Double latitude, Double longitude,
                                       int raioKm);
}
