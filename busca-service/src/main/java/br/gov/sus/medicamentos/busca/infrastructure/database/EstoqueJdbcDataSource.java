package br.gov.sus.medicamentos.busca.infrastructure.database;

import br.gov.sus.medicamentos.busca.adapter.datasource.IEstoqueDataSource;
import br.gov.sus.medicamentos.busca.adapter.datasource.LoteEmEstoqueDTO;
import br.gov.sus.medicamentos.busca.adapter.datasource.PosicaoDTO;
import br.gov.sus.medicamentos.busca.adapter.datasource.UnidadeDTO;
import br.gov.sus.medicamentos.busca.infrastructure.config.CacheConfig;
import java.sql.Types;
import java.util.List;
import java.util.Optional;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class EstoqueJdbcDataSource implements IEstoqueDataSource {

    private static final double KM_POR_GRAU = 111;

    private final JdbcClient jdbc;

    public EstoqueJdbcDataSource(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<PosicaoDTO> buscarPosicoesPorPrefixoDeCep(String prefixo) {
        return jdbc.sql("""
                SELECT latitude, longitude FROM estabelecimento
                WHERE left(cep, length(:prefixo)) = :prefixo AND codigo_cnes > 0
                  AND latitude IS NOT NULL AND longitude IS NOT NULL
                """)
                .param("prefixo", prefixo).query(PosicaoDTO.class).list();
    }

    @Override
    public Optional<UnidadeDTO> buscarUnidade(long codigoCnes) {
        return jdbc.sql("""
                SELECT codigo_cnes, nome, logradouro, numero, bairro, municipio, uf, telefone, codigo_municipio,
                       latitude, longitude
                FROM estabelecimento WHERE codigo_cnes = ? AND codigo_cnes > 0
                """)
                .param(codigoCnes).query(UnidadeDTO.class).optional();
    }

    @Override
    @Cacheable(CacheConfig.LOTES)
    public List<LoteEmEstoqueDTO> buscarLotes(String medicamento, Integer codigoMunicipio, Double latitude,
                                              Double longitude, int raioKm) {
        return jdbc.sql("""
                WITH termo AS (SELECT lower(f_unaccent(:medicamento)) AS t),
                med AS (
                    SELECT codigo_catmat, descricao, word_similarity(t, descricao_normalizada) AS semelhanca
                    FROM medicamento, termo WHERE t <% descricao_normalizada)
                SELECT u.codigo_cnes, u.nome, u.logradouro, u.numero, u.bairro, u.municipio, u.uf, u.telefone,
                       u.codigo_municipio, u.latitude, u.longitude, m.codigo_catmat, m.descricao, s.quantidade,
                       s.data_validade, s.data_coleta
                FROM med m
                JOIN estoque_atual s ON s.codigo_catmat = m.codigo_catmat
                JOIN estabelecimento u ON u.codigo_cnes = s.codigo_cnes
                WHERE u.codigo_cnes > 0 AND s.quantidade > 0
                  AND (u.codigo_municipio = :municipio
                       OR (abs(u.latitude - :lat) <= :raio / :kmPorGrau
                           AND abs(u.longitude - :lon) <= :raio / (:kmPorGrau * cos(radians(:lat)))))
                ORDER BY m.semelhanca DESC, m.descricao
                """)
                .param("medicamento", medicamento)
                .param("municipio", codigoMunicipio, Types.INTEGER)
                .param("lat", latitude, Types.DOUBLE)
                .param("lon", longitude, Types.DOUBLE)
                .param("raio", raioKm)
                .param("kmPorGrau", KM_POR_GRAU)
                .query(LoteEmEstoqueDTO.class).list();
    }
}
