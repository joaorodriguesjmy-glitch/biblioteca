/** Detalhe: álbum (opcional). */
public final class Musica extends Midia {
    public Musica(long id, String titulo, String artista, int ano, String album) {
        super(id, titulo, artista, ano, album);
    }

    @Override public String tipo() { return "MUSICA"; }
}
