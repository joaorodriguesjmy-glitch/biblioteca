import java.io.IOException;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.file.*;
import java.util.*;

import static java.nio.charset.StandardCharsets.UTF_8;

public final class Biblioteca {
    private final Path arquivo;
    private Map<Long, Midia> itens = new TreeMap<>();

    public Biblioteca(Path arquivo) throws IOException {
        this.arquivo = arquivo.toAbsolutePath();
        if (Files.exists(this.arquivo)) carregar();
    }

    public synchronized List<Midia> buscar(String termo, String tipo) {
        String t = termo == null ? "" : termo.trim().toLowerCase(Locale.ROOT);
        return itens.values().stream()
                .filter(m -> tipo == null || tipo.isEmpty() || m.tipo().equals(tipo))
                .filter(m -> (m.titulo() + "\n" + m.autor()).toLowerCase(Locale.ROOT).contains(t))
                .toList();
    }

    public synchronized Midia adicionar(String tipo, String titulo, String autor, int ano, String detalhe)
            throws IOException {
        long id = itens.keySet().stream().mapToLong(Long::longValue).max().orElse(0) + 1;
        Midia nova = Midia.criar(tipo, id, titulo, autor, ano, detalhe);
        Map<Long, Midia> copia = new TreeMap<>(itens);
        copia.put(id, nova);
        salvar(copia);
        return nova;
    }

    public synchronized Midia atualizar(long id, String tipo, String titulo, String autor, int ano, String detalhe)
            throws IOException {
        exigir(id);
        Midia nova = Midia.criar(tipo, id, titulo, autor, ano, detalhe);
        Map<Long, Midia> copia = new TreeMap<>(itens);
        copia.put(id, nova);
        salvar(copia);
        return nova;
    }

    public synchronized void remover(long id) throws IOException {
        exigir(id);
        Map<Long, Midia> copia = new TreeMap<>(itens);
        copia.remove(id);
        salvar(copia);
    }

    private void exigir(long id) {
        if (!itens.containsKey(id)) throw new NoSuchElementException("Item " + id + " não encontrado.");
    }

    private void carregar() throws IOException {
        int numero = 0;
        for (String linha : Files.readAllLines(arquivo, UTF_8)) {
            numero++;
            try {
                String[] c = linha.split("\t", -1);
                if (c.length != 6) throw new IllegalArgumentException("quantidade de campos");
                long id = Long.parseLong(c[0]);
                Midia m = Midia.criar(c[1], id, dec(c[2]), dec(c[3]), Integer.parseInt(c[4]), dec(c[5]));
                if (itens.put(id, m) != null) throw new IllegalArgumentException("id repetido");
            } catch (IllegalArgumentException e) {
                // Interrompe a carga para não sobrescrever um arquivo corrompido.
                throw new IOException("Linha " + numero + " inválida em " + arquivo, e);
            }
        }
    }

    /** Grava em arquivo temporário e só então troca. A memória muda apenas se a gravação der certo. */
    private void salvar(Map<Long, Midia> novos) throws IOException {
        List<String> linhas = novos.values().stream()
                .map(m -> String.join("\t", Long.toString(m.id()), m.tipo(), enc(m.titulo()),
                        enc(m.autor()), Integer.toString(m.ano()), enc(m.detalhe())))
                .toList();
        Path temp = arquivo.resolveSibling(arquivo.getFileName() + ".tmp");
        Files.write(temp, linhas, UTF_8);
        try {
            Files.move(temp, arquivo, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temp, arquivo, StandardCopyOption.REPLACE_EXISTING);
        }
        itens = novos;
    }

    private static String enc(String s) { return URLEncoder.encode(s, UTF_8); }
    private static String dec(String s) { return URLDecoder.decode(s, UTF_8); }
}
