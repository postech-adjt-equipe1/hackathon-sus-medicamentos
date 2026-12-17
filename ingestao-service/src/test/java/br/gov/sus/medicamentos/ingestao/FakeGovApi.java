package br.gov.sus.medicamentos.ingestao;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;

/** API do governo falsa: devolve 503 nas primeiras N chamadas de estoque (prova do retry). */
class FakeGovApi implements AutoCloseable {
    final HttpServer server;
    final AtomicInteger chamadasEstoque = new AtomicInteger();
    volatile int falhasRestantes = 0;
    volatile String estoqueJson = "";

    FakeGovApi() throws IOException {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/daf/estoque-medicamentos-bnafar-horus", ex -> {
            chamadasEstoque.incrementAndGet();
            if (falhasRestantes > 0) {
                falhasRestantes--;
                responder(ex, 503, "{\"message\":\"indisponivel\"}");
                return;
            }
            boolean primeiraPagina = ex.getRequestURI().getQuery().contains("offset=0");
            responder(ex, 200, primeiraPagina ? estoqueJson : "{\"parametros\":[]}");
        });
        server.createContext("/cnes/estabelecimentos", ex -> responder(ex, 200, !ex.getRequestURI().getQuery().contains("offset=0") ? "{\"estabelecimentos\":[]}" : """
                {"estabelecimentos":[{"codigo_cnes":17841,"nome_razao_social":"PREFEITURA MUNICIPAL DE PATO BRANCO",
                "nome_fantasia":"UNIDADE CENTRAL DE SAUDE","codigo_uf":41,"codigo_municipio":411850,"codigo_cep_estabelecimento":"85501074",
                "endereco_estabelecimento":"RUA PARANA","numero_estabelecimento":"340","bairro_estabelecimento":"CENTRO",
                "latitude_estabelecimento_decimo_grau":-26.2466708,"longitude_estabelecimento_decimo_grau":-52.6876691}]}"""));
        server.createContext("/economia-da-saude/bps", ex -> responder(ex, 200, """
                {"bps":[{"codigoCatmat":"266863","dataCompra":"2026-06-08","precoUnitario":5.0},
                {"codigoCatmat":"266863","dataCompra":"2026-07-01","precoUnitario":7.0},
                {"codigoCatmat":"266863","dataCompra":"2026-08-01","precoUnitario":900.0}]}"""));
        server.createContext("/macrorregiao-e-regiao-de-saude/municipio", ex -> responder(ex, 200, !ex.getRequestURI().getQuery().contains("offset=0") ? "{\"macrorregiao_regiao_saude_municipios\":[]}" : """
                {"macrorregiao_regiao_saude_municipios":[
                {"codigo_regiao_saude":"41007","regiao_saude":"7a RS PATO BRANCO","codigo_macrorregiao_saude":"4108","macrorregiao_saude":"OESTE","codigo_municipio":"411850","municipio":"PR - PATO BRANCO"},
                {"codigo_regiao_saude":"41007","regiao_saude":"7a RS PATO BRANCO","codigo_macrorregiao_saude":"4108","macrorregiao_saude":"OESTE","codigo_municipio":"410070","municipio":"PR - BELA VISTA DA CAROBA"}]}"""));
        server.start();
    }

    String url() {
        return "http://localhost:" + server.getAddress().getPort();
    }

    private static void responder(com.sun.net.httpserver.HttpExchange ex, int status, String body) throws IOException {
        byte[] b = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", "application/json");
        ex.sendResponseHeaders(status, b.length);
        try (var os = ex.getResponseBody()) { os.write(b); }
    }

    static String item(String catmat, String desc, double qtd, String lote, String validade) {
        return """
                {"codigo_uf":41,"codigo_municipio":411850,"codigo_cnes":17841,"data_posicao_estoque":"2026-12-10",
                "codigo_catmat":"%s","quantidade_estoque":%s,"numero_lote":"%s","data_validade":"%s 00:00:00-03",
                "sigla_programa_saude":"AF","sigla_sistema_origem":"HORUS","descricao_produto":"%s","municipio":"PATO BRANCO","uf":"PR",
                "razao_social":"PREFEITURA","nome_fantasia":"UCS","cep":"85501074","latitude":-26.24,"longitude":-52.68}"""
                .formatted(catmat, qtd, lote, validade, desc);
    }

    @Override
    public void close() {
        server.stop(0);
    }
}
