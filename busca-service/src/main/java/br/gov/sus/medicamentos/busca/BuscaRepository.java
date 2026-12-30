package br.gov.sus.medicamentos.busca;

import br.gov.sus.medicamentos.busca.BrasilApiClient.Local;
import java.time.LocalDate;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class BuscaRepository {

    private static final int RAIO_KM = 50;

    private final JdbcClient jdbc;

    public BuscaRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public record Linha(long codigoCnes, String nome, String logradouro, String numero, String bairro, String municipio,
                        String uf, String telefone, Double distanciaKm, String codigoCatmat, String descricao,
                        double quantidade, LocalDate dataColeta) {}

    public List<Linha> buscar(String medicamento, Local local, LocalDate hoje) {
        return jdbc.sql("""
                WITH termo AS (SELECT lower(f_unaccent(:medicamento)) AS t),
                med AS (
                    SELECT codigo_catmat, descricao, word_similarity(t, descricao_normalizada) AS semelhanca
                    FROM medicamento, termo WHERE t <% descricao_normalizada),
                unidade AS (
                    SELECT e.*, 6371 * 2 * asin(sqrt(
                               power(sin(radians(latitude - :lat) / 2), 2)
                               + cos(radians(:lat)) * cos(radians(latitude))
                                 * power(sin(radians(longitude - :lon) / 2), 2))) AS distancia_km
                    FROM estabelecimento e WHERE codigo_cnes > 0)
                SELECT u.codigo_cnes, u.nome, u.logradouro, u.numero, u.bairro, u.municipio, u.uf, u.telefone,
                       round(u.distancia_km::numeric, 1) AS distancia_km,
                       m.codigo_catmat, m.descricao, sum(s.quantidade) AS quantidade, max(s.data_coleta) AS data_coleta
                FROM med m
                JOIN estoque_atual s ON s.codigo_catmat = m.codigo_catmat
                JOIN unidade u ON u.codigo_cnes = s.codigo_cnes
                WHERE (u.codigo_municipio = :municipio OR u.distancia_km <= :raio)
                  AND s.quantidade > 0 AND (s.data_validade IS NULL OR s.data_validade >= :hoje)
                GROUP BY u.codigo_cnes, u.nome, u.logradouro, u.numero, u.bairro, u.municipio, u.uf, u.telefone,
                         u.distancia_km, m.codigo_catmat, m.descricao, m.semelhanca
                ORDER BY u.distancia_km NULLS LAST, u.codigo_cnes, m.semelhanca DESC, m.descricao
                """)
                .param("medicamento", medicamento)
                .param("lat", local.latitude(), java.sql.Types.DOUBLE)
                .param("lon", local.longitude(), java.sql.Types.DOUBLE)
                .param("municipio", local.municipio(), java.sql.Types.INTEGER)
                .param("raio", RAIO_KM)
                .param("hoje", hoje)
                .query(Linha.class).list();
    }
}
