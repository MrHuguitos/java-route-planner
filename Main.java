import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.math.BigDecimal;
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

        BuscadorRota buscador = new BuscadorDijkstra();
        PlanejadorRotas planejador = new PlanejadorRotas(buscador);
        List<Veiculo> frota = new ArrayList<>();

        try {
            frota.add(new Motocicleta("ABC1D23", "Honda CG 160", 40.0, 160));
            frota.add(new Carro("DEF4G56", "Renault Logan", 350.0, 510));
            frota.add(new Furgao("HIJ7K89", "Fiat Fiorino", 650.0, 3.3));
            frota.add(new Caminhao("LMN0P12", "VW Constellation", 6000.0, 35.0, 3));
        } catch (RegraNegocioException e) {
            System.err.println("Erro ao cadastrar frota: " + e.getMessage());
        }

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

            System.out.print("Peso da carga (kg): ");
            double pesoCarga = Double.parseDouble(scanner.nextLine().trim());

            Rota rota = planejador.planejar(malha, origem, destino);
            
            System.out.println();
            
            if (rota.foiEncontrada()) {
                System.out.println("\n" + rota);
                System.out.println("\n--- Cotação por Veículo ---");
            
                for (Veiculo v : frota) {
                    try {
                        BigDecimal custo = v.calcularCustoFrete(rota, pesoCarga);
                        System.out.printf("%s -> Frete: R$ %s%n", v.getModelo(), custo);
                    } catch (RegraNegocioException e) {
                        System.out.printf("%s -> Não atende: %s%n", v.getModelo(), e.getMessage());
                    }
                }
            }
            else System.out.println("Não há rota disponível entre " + origem + " e " + destino + ".");

            System.out.print("\nDeseja buscar outra rota? (s/n): ");
            continuar = scanner.nextLine().trim();
        } while (continuar.equalsIgnoreCase("s"));

        System.out.println("Encerrando o routeplanner.");
        scanner.close();
    }
}