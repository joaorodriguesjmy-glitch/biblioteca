import java.time.Year;

public abstract class Midia {
    private final long id;
    private final String titulo;
    private final String autor;
    private final int ano;
    private final String detalhe;

    protected Midia(long id, String titulo, String autor, int ano, String detalhe) {
        this.id = id;
        this.titulo = obrigatorio(titulo, "título");
        this.autor = obrigatorio(autor, "autor, artista ou diretor");
        if (ano < 1 || ano > Year.now().getValue() + 1) {
            throw new IllegalArgumentException("Ano inválido: " + ano);
        }
        this.ano = ano;
        this.detalhe = detalhe == null ? "" : detalhe.trim();
    }

    private static String obrigatorio(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("Preencha o campo " + campo + ".");
        }
        return valor.trim();
    }

    public static Midia criar(String tipo, long id, String titulo, String autor, int ano, String detalhe) {
        return switch (tipo == null ? "" : tipo) {
            case "LIVRO" -> new Livro(id, titulo, autor, ano, detalhe);
            case "MUSICA" -> new Musica(id, titulo, autor, ano, detalhe);
            case "VIDEO" -> new Video(id, titulo, autor, ano, detalhe);
            default -> throw new IllegalArgumentException("Tipo inválido: " + tipo);
        };
    }

    public abstract String tipo();

    public long id() { return id; }
    public String titulo() { return titulo; }
    public String autor() { return autor; }
    public int ano() { return ano; }
    public String detalhe() { return detalhe; }
}
