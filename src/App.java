import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Collectors;

import static java.nio.charset.StandardCharsets.UTF_8;

public final class App {
    private static final int PORTA = 8080;
    private static final int LIMITE_CORPO = 10_000;

    public static void main(String[] args) throws IOException {
        Biblioteca biblioteca = new Biblioteca(Path.of("biblioteca.tsv"));
        HttpServer servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", PORTA), 0);
        servidor.createContext("/", troca -> tratar(troca, biblioteca));
        servidor.start();
        System.out.println("Abra http://localhost:" + PORTA);
    }

    private static void tratar(HttpExchange troca, Biblioteca biblioteca) throws IOException {
        try (troca) {
            try {
                rotear(troca, biblioteca);
            } catch (IllegalArgumentException e) {
                erro(troca, 400, e.getMessage());
            } catch (NoSuchElementException e) {
                erro(troca, 404, e.getMessage());
            } catch (IOException | RuntimeException e) {
                e.printStackTrace();
                erro(troca, 500, "Erro interno. Veja o terminal.");
            }
        }
    }

    private static void rotear(HttpExchange troca, Biblioteca biblioteca) throws IOException {
        // Bloqueia DNS rebinding.
        String host = troca.getRequestHeaders().getFirst("Host");
        if (!("localhost:" + PORTA).equals(host) && !("127.0.0.1:" + PORTA).equals(host)) {
            erro(troca, 403, "Host não permitido.");
            return;
        }
        String metodo = troca.getRequestMethod();
        String caminho = troca.getRequestURI().getPath();

        if (metodo.equals("GET") && caminho.equals("/")) {
            responder(troca, 200, "text/html", Files.readString(Path.of("web", "index.html")));
            return;
        }
        if (metodo.equals("GET") && caminho.equals("/fundo.jpg")) {
            Path imagem = Path.of("web", "fundo.jpg");
            if (!Files.exists(imagem)) {
                erro(troca, 404, "Imagem não encontrada.");
                return;
            }
            byte[] dados = Files.readAllBytes(imagem);
            troca.getResponseHeaders().set("Content-Type", "image/jpeg");
            troca.sendResponseHeaders(200, dados.length);
            troca.getResponseBody().write(dados);
            return;
        }
        // Outro site não consegue enviar este cabeçalho sem preflight (proteção CSRF).
        if (!metodo.equals("GET") && troca.getRequestHeaders().getFirst("X-Biblioteca") == null) {
            erro(troca, 403, "Requisição não permitida.");
            return;
        }
        if (caminho.equals("/api/itens") && metodo.equals("GET")) {
            Map<String, String> q = formulario(troca.getRequestURI().getRawQuery());
            String json = biblioteca.buscar(q.get("q"), q.get("tipo")).stream()
                    .map(App::json).collect(Collectors.joining(",", "[", "]"));
            responder(troca, 200, "application/json", json);
        } else if (caminho.equals("/api/itens") && metodo.equals("POST")) {
            Map<String, String> f = corpo(troca);
            Midia m = biblioteca.adicionar(f.get("tipo"), f.get("titulo"), f.get("autor"), ano(f), f.get("detalhe"));
            responder(troca, 201, "application/json", json(m));
        } else if (caminho.matches("/api/itens/\\d{1,18}") && metodo.equals("PUT")) {
            Map<String, String> f = corpo(troca);
            Midia m = biblioteca.atualizar(id(caminho), f.get("tipo"), f.get("titulo"), f.get("autor"),
                    ano(f), f.get("detalhe"));
            responder(troca, 200, "application/json", json(m));
        } else if (caminho.matches("/api/itens/\\d{1,18}") && metodo.equals("DELETE")) {
            biblioteca.remover(id(caminho));
            troca.sendResponseHeaders(204, -1);
        } else {
            erro(troca, 404, "Rota não encontrada.");
        }
    }

    private static long id(String caminho) {
        return Long.parseLong(caminho.substring(caminho.lastIndexOf('/') + 1));
    }

    private static int ano(Map<String, String> f) {
        try {
            return Integer.parseInt(f.getOrDefault("ano", "").trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Informe um ano numérico.");
        }
    }

    private static Map<String, String> corpo(HttpExchange troca) throws IOException {
        byte[] dados = troca.getRequestBody().readNBytes(LIMITE_CORPO + 1);
        if (dados.length > LIMITE_CORPO) throw new IllegalArgumentException("Dados grandes demais.");
        return formulario(new String(dados, UTF_8));
    }

    private static Map<String, String> formulario(String texto) {
        Map<String, String> mapa = new HashMap<>();
        if (texto == null) return mapa;
        for (String par : texto.split("&")) {
            String[] kv = par.split("=", 2);
            if (kv.length == 2) mapa.put(URLDecoder.decode(kv[0], UTF_8), URLDecoder.decode(kv[1], UTF_8));
        }
        return mapa;
    }

    private static String json(Midia m) {
        return "{\"id\":" + m.id() + ",\"tipo\":" + texto(m.tipo()) + ",\"titulo\":" + texto(m.titulo())
                + ",\"autor\":" + texto(m.autor()) + ",\"ano\":" + m.ano()
                + ",\"detalhe\":" + texto(m.detalhe()) + "}";
    }

    private static String texto(String s) {
        StringBuilder sb = new StringBuilder("\"");
        for (char c : s.toCharArray()) {
            if (c == '"' || c == '\\') sb.append('\\').append(c);
            else if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
            else sb.append(c);
        }
        return sb.append('"').toString();
    }

    private static void erro(HttpExchange troca, int status, String mensagem) throws IOException {
        responder(troca, status, "application/json", "{\"erro\":" + texto(String.valueOf(mensagem)) + "}");
    }

    private static void responder(HttpExchange troca, int status, String tipo, String conteudo) throws IOException {
        byte[] dados = conteudo.getBytes(UTF_8);
        troca.getResponseHeaders().set("Content-Type", tipo + "; charset=utf-8");
        troca.sendResponseHeaders(status, dados.length);
        troca.getResponseBody().write(dados);
    }
}
