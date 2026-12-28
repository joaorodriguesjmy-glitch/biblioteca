/** Detalhe: ISBN (opcional). */
public final class Livro extends Midia {
    public Livro(long id, String titulo, String autor, int ano, String isbn) {
        super(id, titulo, autor, ano, isbn);
        if (!detalhe().isEmpty() && !detalhe().replace("-", "").matches("\\d{9}[\\dXx]|\\d{13}")) {
            throw new IllegalArgumentException("ISBN deve ter 10 ou 13 dígitos.");
        }
    }

    @Override public String tipo() { return "LIVRO"; }
}
