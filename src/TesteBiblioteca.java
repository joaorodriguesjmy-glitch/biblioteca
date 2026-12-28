import java.nio.file.Files;
import java.nio.file.Path;

public final class TesteBiblioteca {
    public static void main(String[] args) throws Exception {
        Path arquivo = Files.createTempDirectory("bib").resolve("teste.tsv");
        Biblioteca b = new Biblioteca(arquivo);
        Midia livro = b.adicionar("LIVRO", "Dom\tCasmurro", "Machado de Assis", 1899, "");
        verificar(new Biblioteca(arquivo).buscar("casmurro", "LIVRO").size() == 1, "persistência");
        verificar(b.buscar("", "VIDEO").isEmpty(), "filtro por tipo");
        try {
            b.adicionar("VIDEO", "X", "Y", 2000, "abc");
            throw new AssertionError("duração inválida aceita");
        } catch (IllegalArgumentException esperado) {
            verificar(b.buscar("", "").size() == 1, "item inválido não entra");
        }
        b.remover(livro.id());
        verificar(new Biblioteca(arquivo).buscar("", "").isEmpty(), "remoção");
        System.out.println("Todos os testes passaram.");
    }

    private static void verificar(boolean condicao, String nome) {
        if (!condicao) throw new AssertionError("Falhou: " + nome);
    }
}
