import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

public class LeitorArquivo {
    private String caminho;

    public LeitorArquivo(String caminho) {
        this.caminho = caminho;
    }

    public void carregar(MalhaRodoviaria malha) {
        try (BufferedReader br = new BufferedReader(new FileReader(caminho, StandardCharsets.UTF_8))) {
            String linha = br.readLine();

            if (linha == null) return;
            
            while (linha != null) {
                String[] partes = linha.trim().split(";");

                String origem = partes[0];
                String destino = partes[1];
                int distancia = Integer.parseInt(partes[2]);
                
                malha.adicionarEstrada(new Estrada(new Cidade(origem), new Cidade(destino), distancia));

                linha = br.readLine();
            }
        } catch (IOException e) {
            System.err.println("Erro ao ler o arquivo: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
