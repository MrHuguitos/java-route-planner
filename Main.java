import java.io.Console;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.NoSuchElementException;
import java.util.Scanner;
import java.util.UUID;

public class Main {
    private final Scanner entrada;
    private final SistemaFretes sistema;
    private final GerenciadorArquivos arquivos;

    private Main(Scanner entrada, SistemaFretes sistema, GerenciadorArquivos arquivos) {
        this.entrada = entrada;
        this.sistema = sistema;
        this.arquivos = arquivos;
    }

    public static void main(String[] args) {
        if (args.length > 2) {
            System.err.println("Uso: java -cp build/classes Main [arquivo_malha] [pasta_dados]");
            return;
        }
        String malhaInicial = args.length > 0 ? args[0] : "data/rn.txt";
        Path pasta = Path.of(args.length > 1 ? args[1] : "data/sistema");
        try (Scanner entrada = new Scanner(System.in, charsetEntrada());
                GerenciadorArquivos arquivos = new GerenciadorArquivos(pasta)) {
            SistemaFretes sistema;
            if (arquivos.existe()) {
                sistema = arquivos.carregar();
                System.out.println("Dados recuperados de " + pasta.resolve("sistema.txt"));
            } else {
                MalhaRodoviaria malha = new MalhaRodoviaria();
                new LeitorArquivo(malhaInicial).carregar(malha);
                sistema = new SistemaFretes(malha);
                Main configuracao = new Main(entrada, sistema, arquivos);
                configuracao.configurarGerente();
                sistema.adicionarVeiculo(new Motocicleta("ABC1D23", "Honda CG 160", 40, 160));
                sistema.adicionarVeiculo(new Carro("DEF4G56", "Renault Logan", 350, 510));
                sistema.adicionarVeiculo(new Furgao("HIJ7K89", "Fiat Fiorino", 650, 3.3));
                sistema.adicionarVeiculo(new Caminhao("LMN0P12", "VW Constellation", 6000, 35, 3));
                arquivos.salvar(sistema);
                System.out.println("Configuração inicial salva. Use a opção 1 para entrar.");
            }
            System.out.println("Malha carregada: " + sistema.listarCidades().size() + " cidades.");
            new Main(entrada, sistema, arquivos).executar();
        } catch (NoSuchElementException e) {
            System.out.println("Entrada encerrada. Todas as operações confirmadas já foram salvas.");
        } catch (IOException e) {
            System.err.println("Falha de persistência: " + e.getMessage());
            System.err.println("Aplicação encerrada. A última alteração pode não ter sido salva; verifique o arquivo antes de reiniciar.");
        } catch (RegraNegocioException e) {
            System.err.println("Falha na configuração: " + e.getMessage());
        }
    }

    private void configurarGerente() throws RegraNegocioException {
        System.out.println("Primeira execução: cadastre o gerente responsável.");
        while (true) {
            try {
                String nome = texto("Nome: ");
                String login = texto("Login: ");
                String senha = senha();
                String matricula = texto("Matrícula: ");
                String hub = texto("Hub responsável: ");
                sistema.cadastrarPrimeiroGerente(new GerenteLogistica(UUID.randomUUID().toString(), nome, login, senha, matricula, hub));
                return;
            } catch (IllegalArgumentException e) {
                System.out.println("Cadastro inválido: " + e.getMessage());
            }
        }
    }

    private void executar() throws IOException {
        while (true) {
            menu();
            try {
                int opcao = inteiro("Opção: ");
                boolean alterou = false;
                switch (opcao) {
                    case 0: System.out.println("Encerrando o Route Planner."); return;
                    case 1:
                        String login = texto("Login: ");
                        System.out.println("Usuário autenticado: " + sistema.login(login, senha()));
                        break;
                    case 2: cadastrarVeiculo(); alterou = true; break;
                    case 3: sistema.listarFrota().forEach(System.out::println); break;
                    case 4:
                        String acao = texto("Remover (r) ou atualizar modelo (a)? ");
                        String placa = texto("Placa: ");
                        if (acao.equalsIgnoreCase("r")) sistema.removerVeiculo(placa);
                        else if (acao.equalsIgnoreCase("a")) sistema.atualizarVeiculo(placa, texto("Novo modelo: "));
                        else throw new IllegalArgumentException("Escolha r ou a.");
                        alterou = true;
                        break;
                    case 5: sistema.cadastrarCidade(texto("Nome da nova cidade: ")); alterou = true; break;
                    case 6:
                        sistema.cadastrarEstrada(texto("Origem: "), texto("Destino: "), inteiro("Distância (km inteiros): "));
                        alterou = true;
                        break;
                    case 7:
                        String nome = texto("Nome do cliente: ");
                        String novoLogin = texto("Login: ");
                        String novaSenha = senha();
                        String documento = texto("CPF/CNPJ: ");
                        sistema.cadastrarCliente(nome, novoLogin, novaSenha, documento, texto("Cidade base: "));
                        alterou = true;
                        break;
                    case 8:
                        System.out.println(sistema.getUsuarioAtual());
                        sistema.consultarPedidos().forEach(System.out::println);
                        break;
                    case 9:
                        sistema.simularCotacao(texto("Origem: "), texto("Destino: "), decimal("Peso (kg): ")).forEach(System.out::println);
                        break;
                    case 10:
                        PedidoFrete pedido = sistema.solicitarPedido(texto("Origem: "), texto("Destino: "), texto("Placa escolhida na cotação: "), decimal("Peso (kg): "));
                        arquivos.salvar(sistema);
                        System.out.println("Pedido criado e salvo:\n" + pedido);
                        break;
                    case 11: mudarStatus(StatusPedido.PAGO); alterou = true; break;
                    case 12: mudarStatus(StatusPedido.EM_TRANSITO); alterou = true; break;
                    case 13: mudarStatus(StatusPedido.ENTREGUE); alterou = true; break;
                    case 14: mudarStatus(StatusPedido.CANCELADO); alterou = true; break;
                    case 15: System.out.println(sistema.gerarRelatorioOperacional()); break;
                    default: System.out.println("Opção inválida. Escolha de 0 a 15.");
                }
                if (alterou) {
                    arquivos.salvar(sistema);
                    System.out.println("Operação concluída e salva.");
                }
            } catch (RegraNegocioException | IllegalArgumentException e) {
                System.out.println("Operação recusada: " + e.getMessage());
            }
        }
    }

    private void cadastrarVeiculo() throws RegraNegocioException {
        String tipo = texto("Tipo (1 moto, 2 carro, 3 furgão, 4 caminhão): ");
        String placa = texto("Placa: ");
        String modelo = texto("Modelo: ");
        double capacidade = decimal("Capacidade (kg): ");
        Veiculo veiculo;
        switch (tipo) {
            case "1": veiculo = new Motocicleta(placa, modelo, capacidade, inteiro("Cilindradas: ")); break;
            case "2": veiculo = new Carro(placa, modelo, capacidade, inteiro("Porta-malas (L): ")); break;
            case "3": veiculo = new Furgao(placa, modelo, capacidade, decimal("Compartimento (m³): ")); break;
            case "4": veiculo = new Caminhao(placa, modelo, capacidade, decimal("Baú (m³): "), inteiro("Eixos: ")); break;
            default: throw new IllegalArgumentException("Tipo de veículo inválido.");
        }
        sistema.cadastrarVeiculo(veiculo);
    }

    private void mudarStatus(StatusPedido status) throws RegraNegocioException {
        sistema.consultarPedidos().forEach(System.out::println);
        sistema.alterarStatus(texto("ID completo do pedido: "), status);
    }

    private void menu() {
        System.out.println("\n--- Route Planner | G = gerente, C = cliente ---");
        System.out.println("1 Login / trocar usuário              2 Cadastrar veículo [G]");
        System.out.println("3 Listar frota [G]                    4 Remover / atualizar veículo [G]");
        System.out.println("5 Cadastrar cidade [G]                6 Cadastrar estrada [G]");
        System.out.println("7 Cadastrar cliente (público)         8 Meus dados / pedidos (todos para G)");
        System.out.println("9 Simular cotação                     10 Solicitar frete [C]");
        System.out.println("11 Pagar pedido [C]                   12 Despachar carga [G]");
        System.out.println("13 Confirmar entrega [G]              14 Cancelar pedido [C]");
        System.out.println("15 Relatório operacional [G]          0 Sair");
    }

    private String texto(String mensagem) {
        Console console = System.console();
        if (console != null) {
            String linha = console.readLine("%s", mensagem);
            if (linha == null) throw new NoSuchElementException();
            return linha.trim();
        }
        System.out.print(mensagem);
        return entrada.nextLine().trim();
    }

    // O JDK informa a codificação da entrada; no Windows ela pode diferir do UTF-8.
    // No terminal interativo, texto() e senha() usam diretamente o mesmo Console.
    static Charset charsetEntrada() {
        return Charset.forName(System.getProperty("stdin.encoding", StandardCharsets.UTF_8.name()));
    }

    private int inteiro(String mensagem) { return Integer.parseInt(texto(mensagem)); }
    private double decimal(String mensagem) { return Double.parseDouble(texto(mensagem).replace(',', '.')); }

    private String senha() {
        Console console = System.console();
        if (console == null) return texto("Senha (mínimo 6 caracteres): ");
        char[] caracteres = console.readPassword("Senha (mínimo 6 caracteres): ");
        if (caracteres == null) throw new NoSuchElementException();
        try { return new String(caracteres); } finally { Arrays.fill(caracteres, '\0'); }
    }
}
