import java.util.Scanner;
import java.nio.charset.StandardCharsets;

public class Main {
    public static void main(String[] args) {
        if (args.length != 1) {
            System.err.println("Uso: java Main <arquivo_da_malha>");
            return;
        }

        String caminho = args[0];
        MalhaRodoviaria malha = new MalhaRodoviaria();

        try {
            LeitorArquivo leitor = new LeitorArquivo(caminho);
            leitor.carregar(malha);
        } catch (Exception e) {
            System.err.println("Erro ao ler o arquivo: " + e.getMessage());
            e.printStackTrace();
            return;
        }

        System.out.println("Malha rodoviária carregada com " + malha.totalCidades() + " cidades.");

        BuscadorRota buscador = new BuscadorDFS();
        PlanejadorRotas planejador = new PlanejadorRotas(buscador);

        Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8);
        String continuar = "";

        do {
            System.out.print("\nCidade de origem: ");
            String origem = scanner.nextLine().trim();

            System.out.print("Cidade de destino: ");
            String destino = scanner.nextLine().trim();

            if (!malha.existeCidade(origem) || !malha.existeCidade(destino)) {
                System.out.println("Cidade de origem ou destino não encontrada.");
                continue;
            }

            Rota rota = planejador.planejar(malha, origem, destino);
            
            System.out.println();
            
            if (rota.foiEncontrada()) System.out.println(rota);
            else System.out.println("Não há rota disponível entre " + origem + " e " + destino + ".");

            System.out.print("\nDeseja buscar outra rota? (s/n): ");
            continuar = scanner.nextLine().trim();
        } while (continuar.equalsIgnoreCase("s"));

        System.out.println("Encerrando o routeplanner.");
        scanner.close();
    }
}