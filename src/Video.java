/** Detalhe: duração em minutos (opcional). */
public final class Video extends Midia {
    public Video(long id, String titulo, String diretor, int ano, String duracao) {
        super(id, titulo, diretor, ano, duracao);
        if (!detalhe().isEmpty() && !detalhe().matches("[1-9]\\d{0,3}")) {
            throw new IllegalArgumentException("Duração deve ser um número de minutos.");
        }
    }

    @Override public String tipo() { return "VIDEO"; }
}
