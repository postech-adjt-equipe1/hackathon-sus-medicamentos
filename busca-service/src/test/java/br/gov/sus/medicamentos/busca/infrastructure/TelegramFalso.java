package br.gov.sus.medicamentos.busca.infrastructure;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

class TelegramFalso {

    static final String TOKEN = "token-de-teste";

    private final ObjectMapper json = new ObjectMapper();
    private final HttpServer servidor;
    private final BlockingQueue<String> recebidas = new LinkedBlockingQueue<>();
    private final BlockingQueue<JsonNode> enviadas = new LinkedBlockingQueue<>();
    private final AtomicLong proximoId = new AtomicLong(100);

    TelegramFalso() {
        try {
            servidor = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        servidor.createContext("/bot" + TOKEN + "/getUpdates", ex -> {
            String atualizacao = esperar(recebidas, 200);
            responder(ex, "{\"ok\":true,\"result\":[%s]}".formatted(atualizacao == null ? "" : atualizacao));
        });
        servidor.createContext("/bot" + TOKEN + "/sendMessage", ex -> {
            enviadas.add(json.readTree(ex.getRequestBody()));
            responder(ex, "{\"ok\":true,\"result\":{}}");
        });
        servidor.createContext("/bot" + TOKEN + "/answerCallbackQuery", ex -> responder(ex, "{\"ok\":true}"));
        servidor.setExecutor(Executors.newCachedThreadPool(r -> {
            var t = new Thread(r);
            t.setDaemon(true);
            return t;
        }));
        servidor.start();
    }

    String url() {
        return "http://localhost:" + servidor.getAddress().getPort();
    }

    void pacienteEscreve(long chat, String tipoDoChat, String texto) {
        recebidas.add("""
                {"update_id":%d,"message":{"message_id":1,"chat":{"id":%d,"type":"%s"},"text":"%s"}}"""
                .formatted(proximoId.getAndIncrement(), chat, tipoDoChat, texto));
    }

    void pacienteTocaNoBotao(long chat, String comando) {
        recebidas.add("""
                {"update_id":%d,"callback_query":{"id":"1","data":"%s","message":{"chat":{"id":%d,"type":"private"}}}}"""
                .formatted(proximoId.getAndIncrement(), comando, chat));
    }

    JsonNode proximaResposta() {
        return esperar(enviadas, 10_000);
    }

    boolean haRespostaPendente() {
        return !enviadas.isEmpty();
    }

    private static <T> T esperar(BlockingQueue<T> fila, long milissegundos) {
        try {
            return fila.poll(milissegundos, TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        }
    }

    private static void responder(HttpExchange ex, String corpo) throws IOException {
        byte[] bytes = corpo.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", "application/json");
        ex.sendResponseHeaders(200, bytes.length);
        try (var os = ex.getResponseBody()) { os.write(bytes); }
    }
}
