package br.gov.sus.medicamentos.ingestao.repository;

import br.gov.sus.medicamentos.events.EstoqueAtualizado;
import br.gov.sus.medicamentos.ingestao.client.GovApiClient.Estabelecimento;
import br.gov.sus.medicamentos.ingestao.client.GovApiClient.MunicipioRegiao;
import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class IngestaoRepository {

    public record ItemKey(long cnes, String catmat) {}

    public record LinhaSnapshot(long cnes, String catmat, String lote, double quantidade, LocalDate validade,
                                LocalDate dataPosicao, String programa, String sistema) {}

    public record Fac(long cnes, String nome, String razao, Integer uf, int municipio, String municipioNome,
                      String ufSigla, String cep, String logradouro, String numero, String bairro, String telefone,
                      String email, Double lat, Double lon) {}

    private final JdbcTemplate jdbc;

    public IngestaoRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void upsertEstabelecimentoCnes(List<Estabelecimento> lista) {
        jdbc.batchUpdate("""
                INSERT INTO estabelecimento (codigo_cnes, nome, razao_social, codigo_uf, codigo_municipio, cep,
                    logradouro, numero, bairro, telefone, email, latitude, longitude)
                VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)
                ON CONFLICT (codigo_cnes) DO UPDATE SET
                    nome = EXCLUDED.nome, razao_social = EXCLUDED.razao_social,
                    codigo_uf = COALESCE(EXCLUDED.codigo_uf, estabelecimento.codigo_uf),
                    cep = COALESCE(EXCLUDED.cep, estabelecimento.cep),
                    logradouro = COALESCE(EXCLUDED.logradouro, estabelecimento.logradouro),
                    numero = COALESCE(EXCLUDED.numero, estabelecimento.numero),
                    bairro = COALESCE(EXCLUDED.bairro, estabelecimento.bairro),
                    telefone = COALESCE(EXCLUDED.telefone, estabelecimento.telefone),
                    email = COALESCE(EXCLUDED.email, estabelecimento.email),
                    latitude = COALESCE(EXCLUDED.latitude, estabelecimento.latitude),
                    longitude = COALESCE(EXCLUDED.longitude, estabelecimento.longitude),
                    atualizado_em = now()
                """, lista, 200, (ps, e) -> {
            ps.setLong(1, e.codigoCnes());
            ps.setString(2, e.nomeFantasia() != null && !e.nomeFantasia().isBlank() ? e.nomeFantasia() : e.razaoSocial());
            ps.setString(3, e.razaoSocial());
            ps.setObject(4, e.codigoUf());
            ps.setInt(5, e.codigoMunicipio());
            ps.setString(6, e.cep());
            ps.setString(7, e.logradouro());
            ps.setString(8, e.numero());
            ps.setString(9, e.bairro());
            ps.setString(10, e.telefone());
            ps.setString(11, e.email());
            ps.setObject(12, e.latitude());
            ps.setObject(13, e.longitude());
        });
    }

    public void upsertEstabelecimentos(List<Fac> lista) {
        jdbc.batchUpdate("""
                INSERT INTO estabelecimento (codigo_cnes, nome, razao_social, codigo_uf, codigo_municipio, municipio, uf,
                    cep, logradouro, numero, bairro, telefone, email, latitude, longitude)
                VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
                ON CONFLICT (codigo_cnes) DO UPDATE SET
                    municipio = COALESCE(EXCLUDED.municipio, estabelecimento.municipio),
                    uf = COALESCE(EXCLUDED.uf, estabelecimento.uf),
                    latitude = COALESCE(estabelecimento.latitude, EXCLUDED.latitude),
                    longitude = COALESCE(estabelecimento.longitude, EXCLUDED.longitude),
                    cep = COALESCE(estabelecimento.cep, EXCLUDED.cep),
                    logradouro = COALESCE(estabelecimento.logradouro, EXCLUDED.logradouro),
                    numero = COALESCE(estabelecimento.numero, EXCLUDED.numero),
                    bairro = COALESCE(estabelecimento.bairro, EXCLUDED.bairro),
                    telefone = COALESCE(estabelecimento.telefone, EXCLUDED.telefone),
                    email = COALESCE(estabelecimento.email, EXCLUDED.email),
                    atualizado_em = now()
                """, lista, 200, (ps, f) -> {
            ps.setLong(1, f.cnes());
            ps.setString(2, f.nome());
            ps.setString(3, f.razao());
            ps.setObject(4, f.uf());
            ps.setInt(5, f.municipio());
            ps.setString(6, f.municipioNome());
            ps.setString(7, f.ufSigla());
            ps.setString(8, f.cep());
            ps.setString(9, f.logradouro());
            ps.setString(10, f.numero());
            ps.setString(11, f.bairro());
            ps.setString(12, f.telefone());
            ps.setString(13, f.email());
            ps.setObject(14, f.lat());
            ps.setObject(15, f.lon());
        });
    }

    public record Med(String codigo, String base, String descricao, String normalizada) {}

    public void upsertMedicamentos(List<Med> meds) {
        jdbc.batchUpdate("""
                INSERT INTO medicamento (codigo_catmat, catmat_base, descricao, descricao_normalizada)
                VALUES (?,?,?,?)
                ON CONFLICT (codigo_catmat) DO UPDATE SET descricao = EXCLUDED.descricao,
                    descricao_normalizada = EXCLUDED.descricao_normalizada, atualizado_em = now()
                """, meds, 200, (ps, m) -> {
            ps.setString(1, m.codigo());
            ps.setString(2, m.base());
            ps.setString(3, m.descricao());
            ps.setString(4, m.normalizada());
        });
    }

    public void upsertSnapshot(LocalDate dataColeta, List<LinhaSnapshot> linhas) {
        jdbc.batchUpdate("""
                INSERT INTO estoque_snapshot (data_coleta, data_posicao_estoque, codigo_cnes, codigo_catmat,
                    numero_lote, quantidade, data_validade, sigla_programa, sistema_origem)
                VALUES (?,?,?,?,?,?,?,?,?)
                ON CONFLICT (data_coleta, codigo_cnes, codigo_catmat, numero_lote) DO UPDATE SET
                    quantidade = EXCLUDED.quantidade, data_validade = EXCLUDED.data_validade,
                    data_posicao_estoque = EXCLUDED.data_posicao_estoque
                """, linhas, 500, (ps, l) -> {
            ps.setDate(1, Date.valueOf(dataColeta));
            ps.setDate(2, l.dataPosicao() == null ? null : Date.valueOf(l.dataPosicao()));
            ps.setLong(3, l.cnes());
            ps.setString(4, l.catmat());
            ps.setString(5, l.lote());
            ps.setBigDecimal(6, BigDecimal.valueOf(l.quantidade()));
            ps.setDate(7, l.validade() == null ? null : Date.valueOf(l.validade()));
            ps.setString(8, l.programa());
            ps.setString(9, l.sistema());
        });
    }

    /** Totais da foto de {@code data} para o município. */
    public Map<ItemKey, Double> totaisDaColeta(LocalDate data, int municipio) {
        return mapaTotais("""
                SELECT s.codigo_cnes, s.codigo_catmat, sum(s.quantidade) AS total
                FROM estoque_snapshot s JOIN estabelecimento e USING (codigo_cnes)
                WHERE s.data_coleta = ? AND e.codigo_municipio = ?
                GROUP BY 1, 2""", Date.valueOf(data), municipio);
    }

    /** Totais da foto mais recente de cada unidade até {@code data} (chamar ANTES de gravar a coleta do dia). */
    public Map<ItemKey, Double> totaisAnteriores(LocalDate data, int municipio) {
        return mapaTotais("""
                SELECT s.codigo_cnes, s.codigo_catmat, sum(s.quantidade) AS total
                FROM estoque_snapshot s
                JOIN estabelecimento e USING (codigo_cnes)
                JOIN (SELECT codigo_cnes, max(data_coleta) AS d FROM estoque_snapshot
                      WHERE data_coleta <= ? GROUP BY codigo_cnes) p
                  ON p.codigo_cnes = s.codigo_cnes AND p.d = s.data_coleta
                WHERE e.codigo_municipio = ?
                GROUP BY 1, 2""", Date.valueOf(data), municipio);
    }

    /** Remove a foto de {@code data} do município, para que uma re-coleta no mesmo dia espelhe a fonte. */
    public void limparColeta(LocalDate data, int municipio) {
        jdbc.update("DELETE FROM estoque_snapshot WHERE data_coleta = ? AND codigo_cnes IN "
                + "(SELECT codigo_cnes FROM estabelecimento WHERE codigo_municipio = ?)", Date.valueOf(data), municipio);
    }

    private Map<ItemKey, Double> mapaTotais(String sql, Object... args) {
        Map<ItemKey, Double> m = new HashMap<>();
        jdbc.query(sql, rs -> {
            m.put(new ItemKey(rs.getLong(1), rs.getString(2)), rs.getDouble(3));
        }, args);
        return m;
    }

    public Map<ItemKey, List<EstoqueAtualizado.Lote>> lotesDaColeta(LocalDate data, int municipio) {
        Map<ItemKey, List<EstoqueAtualizado.Lote>> m = new HashMap<>();
        jdbc.query("""
                SELECT s.codigo_cnes, s.codigo_catmat, s.numero_lote, s.quantidade, s.data_validade
                FROM estoque_snapshot s JOIN estabelecimento e USING (codigo_cnes)
                WHERE s.data_coleta = ? AND e.codigo_municipio = ?""", rs -> {
            var key = new ItemKey(rs.getLong(1), rs.getString(2));
            Date v = rs.getDate(5);
            LocalDate validade = v == null ? null : v.toLocalDate();
            m.computeIfAbsent(key, k -> new ArrayList<>()).add(new EstoqueAtualizado.Lote(
                    rs.getString(3), rs.getDouble(4), validade, validade != null && validade.isBefore(data)));
        }, Date.valueOf(data), municipio);
        return m;
    }

    public String descricao(String catmat) {
        var r = jdbc.queryForList("SELECT descricao FROM medicamento WHERE codigo_catmat = ?", String.class, catmat);
        return r.isEmpty() ? null : r.get(0);
    }

    public Map<String, String> descricoes(java.util.Collection<String> catmats) {
        Map<String, String> m = new HashMap<>();
        if (catmats.isEmpty()) return m;
        String in = String.join(",", java.util.Collections.nCopies(catmats.size(), "?"));
        jdbc.query("SELECT codigo_catmat, descricao FROM medicamento WHERE codigo_catmat IN (" + in + ")",
                rs -> { m.put(rs.getString(1), rs.getString(2)); }, catmats.toArray());
        return m;
    }

    public Map<Long, Integer> municipiosPorCnes(java.util.Collection<Long> cnes) {
        Map<Long, Integer> m = new HashMap<>();
        if (cnes.isEmpty()) return m;
        String in = String.join(",", java.util.Collections.nCopies(cnes.size(), "?"));
        jdbc.query("SELECT codigo_cnes, codigo_municipio FROM estabelecimento WHERE codigo_cnes IN (" + in + ")",
                rs -> { m.put(rs.getLong(1), rs.getInt(2)); }, cnes.toArray());
        return m;
    }

    // ---- preços ----

    /** Códigos CATMAT base em estoque cujo preço está ausente ou mais antigo que {@code validadeDias}. */
    public List<String> catmatsSemPrecoRecente(int validadeDias) {
        return jdbc.queryForList("""
                SELECT DISTINCT m.catmat_base FROM estoque_atual a
                JOIN medicamento m USING (codigo_catmat)
                LEFT JOIN preco_bps p ON p.catmat_base = m.catmat_base
                WHERE m.catmat_base IS NOT NULL AND (p.catmat_base IS NULL OR p.atualizado_em < now() - make_interval(days => ?))
                ORDER BY 1""", String.class, validadeDias);
    }

    public void salvarPreco(String base, double mediana, int amostras, LocalDate ini, LocalDate fim) {
        jdbc.update("""
                INSERT INTO preco_bps (catmat_base, mediana, amostras, periodo_inicio, periodo_fim)
                VALUES (?,?,?,?,?)
                ON CONFLICT (catmat_base) DO UPDATE SET mediana = EXCLUDED.mediana, amostras = EXCLUDED.amostras,
                    periodo_inicio = EXCLUDED.periodo_inicio, periodo_fim = EXCLUDED.periodo_fim, atualizado_em = now()
                """, base, BigDecimal.valueOf(mediana), amostras, Date.valueOf(ini), Date.valueOf(fim));
    }

    // ---- regiões ----

    public void upsertRegioes(List<MunicipioRegiao> lista) {
        jdbc.batchUpdate("""
                INSERT INTO regiao_saude (codigo_municipio, municipio, uf, codigo_regiao, regiao_saude, codigo_macro, macrorregiao)
                VALUES (?,?,?,?,?,?,?)
                ON CONFLICT (codigo_municipio) DO UPDATE SET municipio = EXCLUDED.municipio, uf = EXCLUDED.uf,
                    codigo_regiao = EXCLUDED.codigo_regiao, regiao_saude = EXCLUDED.regiao_saude,
                    codigo_macro = EXCLUDED.codigo_macro, macrorregiao = EXCLUDED.macrorregiao
                """, lista, 500, (ps, r) -> {
            String nome = r.municipio() == null ? "" : r.municipio();
            ps.setInt(1, Integer.parseInt(r.codigoMunicipio()));
            ps.setString(2, nome.contains(" - ") ? nome.substring(nome.indexOf(" - ") + 3) : nome);
            ps.setString(3, nome.contains(" - ") ? nome.substring(0, 2) : null);
            ps.setString(4, r.codigoRegiao());
            ps.setString(5, r.regiaoSaude());
            ps.setString(6, r.codigoMacro());
            ps.setString(7, r.macrorregiao());
        });
    }

    public long totalRegioes() {
        return jdbc.queryForObject("SELECT count(*) FROM regiao_saude", Long.class);
    }

    // ---- consultas da API ----

    public List<Map<String, Object>> lotesVencidos(Integer municipio, LocalDate hoje) {
        String sql = """
                SELECT e.codigo_cnes, e.nome AS unidade, e.codigo_municipio, s.codigo_catmat, m.descricao,
                       s.numero_lote, s.quantidade, s.data_validade, (? - s.data_validade) AS dias_vencido
                FROM estoque_atual s
                JOIN estabelecimento e USING (codigo_cnes)
                JOIN medicamento m USING (codigo_catmat)
                WHERE s.data_validade < ? AND s.quantidade > 0
                """ + (municipio != null ? " AND e.codigo_municipio = ?" : "") + " ORDER BY s.data_validade DESC LIMIT 1000";
        Object[] args = municipio != null
                ? new Object[]{Date.valueOf(hoje), Date.valueOf(hoje), municipio}
                : new Object[]{Date.valueOf(hoje), Date.valueOf(hoje)};
        return jdbc.queryForList(sql, args);
    }

    public Map<String, Object> resumoPreco(String catmatBase) {
        var r = jdbc.queryForList("SELECT * FROM preco_bps WHERE catmat_base = ?", catmatBase);
        return r.isEmpty() ? null : r.get(0);
    }

    public List<Map<String, Object>> regiaoDoMunicipio(int municipio) {
        return jdbc.queryForList("""
                SELECT r2.codigo_municipio, r2.municipio, r2.uf, r2.codigo_regiao, r2.regiao_saude
                FROM regiao_saude r1 JOIN regiao_saude r2 USING (codigo_regiao)
                WHERE r1.codigo_municipio = ? ORDER BY r2.municipio""", municipio);
    }
}
