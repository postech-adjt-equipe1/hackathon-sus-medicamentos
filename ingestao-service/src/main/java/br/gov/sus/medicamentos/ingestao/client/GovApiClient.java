package br.gov.sus.medicamentos.ingestao.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Cliente da API de Dados Abertos do Ministério da Saúde (DEMAS).
 * Todas as chamadas têm retry com backoff exponencial e circuit breaker (Resilience4j, instância "govApi").
 */
@Component
public class GovApiClient {

    private final RestClient rest;

    public GovApiClient(RestClient govRestClient) {
        this.rest = govRestClient;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record EstoqueItem(
            @JsonProperty("codigo_cnes") Long codigoCnes,
            @JsonProperty("codigo_uf") Integer codigoUf,
            @JsonProperty("codigo_municipio") Integer codigoMunicipio,
            @JsonProperty("data_posicao_estoque") String dataPosicaoEstoque,
            @JsonProperty("codigo_catmat") String codigoCatmat,
            @JsonProperty("quantidade_estoque") Double quantidade,
            @JsonProperty("numero_lote") String numeroLote,
            @JsonProperty("data_validade") String dataValidade,
            @JsonProperty("sigla_programa_saude") String siglaPrograma,
            @JsonProperty("sigla_sistema_origem") String sistemaOrigem,
            @JsonProperty("descricao_produto") String descricaoProduto,
            @JsonProperty("municipio") String municipio,
            @JsonProperty("uf") String uf,
            @JsonProperty("razao_social") String razaoSocial,
            @JsonProperty("nome_fantasia") String nomeFantasia,
            @JsonProperty("cep") String cep,
            @JsonProperty("logradouro") String logradouro,
            @JsonProperty("numero_endereco") String numeroEndereco,
            @JsonProperty("bairro") String bairro,
            @JsonProperty("telefone") String telefone,
            @JsonProperty("latitude") Double latitude,
            @JsonProperty("longitude") Double longitude,
            @JsonProperty("email") String email) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record EstoquePagina(@JsonProperty("parametros") List<EstoqueItem> itens) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Estabelecimento(
            @JsonProperty("codigo_cnes") Long codigoCnes,
            @JsonProperty("nome_razao_social") String razaoSocial,
            @JsonProperty("nome_fantasia") String nomeFantasia,
            @JsonProperty("codigo_uf") Integer codigoUf,
            @JsonProperty("codigo_municipio") Integer codigoMunicipio,
            @JsonProperty("codigo_cep_estabelecimento") String cep,
            @JsonProperty("endereco_estabelecimento") String logradouro,
            @JsonProperty("numero_estabelecimento") String numero,
            @JsonProperty("bairro_estabelecimento") String bairro,
            @JsonProperty("numero_telefone_estabelecimento") String telefone,
            @JsonProperty("endereco_email_estabelecimento") String email,
            @JsonProperty("latitude_estabelecimento_decimo_grau") Double latitude,
            @JsonProperty("longitude_estabelecimento_decimo_grau") Double longitude) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record EstabelecimentosPagina(@JsonProperty("estabelecimentos") List<Estabelecimento> itens) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CompraBps(
            @JsonProperty("codigoCatmat") String codigoCatmat,
            @JsonProperty("dataCompra") String dataCompra,
            @JsonProperty("precoUnitario") Double precoUnitario) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record BpsPagina(@JsonProperty("bps") List<CompraBps> itens) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record MunicipioRegiao(
            @JsonProperty("codigo_municipio") String codigoMunicipio,
            @JsonProperty("municipio") String municipio,
            @JsonProperty("codigo_regiao_saude") String codigoRegiao,
            @JsonProperty("regiao_saude") String regiaoSaude,
            @JsonProperty("codigo_macrorregiao_saude") String codigoMacro,
            @JsonProperty("macrorregiao_saude") String macrorregiao) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record RegioesPagina(@JsonProperty("macrorregiao_regiao_saude_municipios") List<MunicipioRegiao> itens) {}

    @Retry(name = "govApi")
    @CircuitBreaker(name = "govApi")
    public List<EstoqueItem> estoque(int municipio, int offset, int limit) {
        var p = rest.get().uri("/daf/estoque-medicamentos-bnafar-horus?codigo_municipio={m}&limit={l}&offset={o}",
                municipio, limit, offset).retrieve().body(EstoquePagina.class);
        return p == null || p.itens() == null ? List.of() : p.itens();
    }

    @Retry(name = "govApi")
    @CircuitBreaker(name = "govApi")
    public List<Estabelecimento> estabelecimentos(int municipio, int offset, int limit) {
        var p = rest.get().uri("/cnes/estabelecimentos?codigo_municipio={m}&limit={l}&offset={o}",
                municipio, limit, offset).retrieve().body(EstabelecimentosPagina.class);
        return p == null || p.itens() == null ? List.of() : p.itens();
    }

    @Retry(name = "govApi")
    @CircuitBreaker(name = "govApi")
    public List<CompraBps> comprasBps(String catmatBase, LocalDate desde, int pagina, int tamanho) {
        var p = rest.get().uri("/economia-da-saude/bps?codigoCatmat={c}&dataCompraInicio={d}&pagina={p}&tamanhoPagina={t}",
                catmatBase, desde, pagina, tamanho).retrieve().body(BpsPagina.class);
        return p == null || p.itens() == null ? List.of() : p.itens();
    }

    @Retry(name = "govApi")
    @CircuitBreaker(name = "govApi")
    public List<MunicipioRegiao> regioes(int offset, int limit) {
        var p = rest.get().uri("/macrorregiao-e-regiao-de-saude/municipio?limit={l}&offset={o}", limit, offset)
                .retrieve().body(RegioesPagina.class);
        return p == null || p.itens() == null ? List.of() : p.itens();
    }
}
