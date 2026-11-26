import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Importa a malha inicial no formato origem;destino;distancia. */
public class LeitorArquivo {
    private final String caminho;
    public LeitorArquivo(String caminho) { this.caminho = caminho; }

    public void carregar(MalhaRodoviaria malha) throws IOException {
        try (BufferedReader br = Files.newBufferedReader(Path.of(caminho), StandardCharsets.UTF_8)) {
            String linha;
            int numero = 0;
            while ((linha = br.readLine()) != null) {
                numero++;
                if (linha.trim().isEmpty()) continue;
                try {
                    String[] partes = linha.split(";", -1);
                    if (partes.length != 3) throw new IllegalArgumentException("Esperado origem;destino;distancia.");
                    malha.adicionarEstrada(new Estrada(new Cidade(partes[0]), new Cidade(partes[1]),
                        Integer.parseInt(partes[2].trim())));
                } catch (IllegalArgumentException e) {
                    throw new IOException("Malha inválida na linha " + numero + ": " + e.getMessage(), e);
                }
            }
        }
    }
}
