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
    private final Terminal terminal;

    private Main(Scanner entrada, SistemaFretes sistema, GerenciadorArquivos arquivos) {
        this.entrada = entrada;
        this.sistema = sistema;
        this.arquivos = arquivos;
        this.terminal = Terminal.padrao();
    }

    public static void main(String[] args) {
        Terminal terminal = Terminal.padrao();
        if (args.length > 2) {
            terminal.erro("Uso: java -cp build/classes Main [arquivo_malha] [pasta_dados]");
            return;
        }
        String malhaInicial = args.length > 0 ? args[0] : "data/rn.txt";
        Path pasta = Path.of(args.length > 1 ? args[1] : "data/sistema");
        try (Scanner entrada = new Scanner(System.in, charsetEntrada());
                GerenciadorArquivos arquivos = new GerenciadorArquivos(pasta)) {
            SistemaFretes sistema;
            if (arquivos.existe()) {
                sistema = arquivos.carregar();
                terminal.sucesso("Dados recuperados de " + pasta.resolve("sistema.txt"));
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
                terminal.sucesso("Configuração inicial salva. Use a opção 1 para entrar.");
            }
            terminal.info("Malha carregada: " + sistema.listarCidades().size() + " cidades.");
            new Main(entrada, sistema, arquivos).executar();
        } catch (NoSuchElementException e) {
            terminal.info("Entrada encerrada. Todas as operações confirmadas já foram salvas.");
        } catch (IOException e) {
            terminal.erro("Falha de persistência: " + e.getMessage());
            terminal.aviso("Aplicação encerrada. A última alteração pode não ter sido salva; verifique o arquivo antes de reiniciar.");
        } catch (RegraNegocioException e) {
            terminal.erro("Falha na configuração: " + e.getMessage());
        }
    }

    private void configurarGerente() throws RegraNegocioException {
        terminal.titulo("Configuração inicial");
        terminal.info("Cadastre o gerente responsável para começar.");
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
                terminal.erro("Cadastro inválido: " + e.getMessage());
            }
        }
    }

    private void executar() throws IOException {
        while (true) {
            menu();
            try {
                int opcao = inteiro("Opção: ");
                validarAcesso(opcao);
                boolean alterou = false;
                PedidoFrete atualizado = null;
                switch (opcao) {
                    case 0: terminal.sucesso("Sessão encerrada. Até a próxima!"); return;
                    case 1:
                        terminal.titulo("Login / trocar usuário");
                        String login = texto("Login: ");
                        Usuario usuario = sistema.login(login, senha());
                        terminal.sucesso("Bem-vindo(a), " + usuario.getNome() + "!");
                        terminal.campo("Perfil", usuario.podeGerenciarFrotaEMalha() ? "Gerente de logística" : "Cliente");
                        break;
                    case 2: cadastrarVeiculo(); alterou = true; break;
                    case 3: terminal.frota(sistema.listarFrota()); break;
                    case 4:
                        terminal.titulo("Remover / atualizar veículo");
                        String acao = texto("Remover (r) ou atualizar modelo (a)? ");
                        String placa = texto("Placa: ");
                        if (acao.equalsIgnoreCase("r")) sistema.removerVeiculo(placa);
                        else if (acao.equalsIgnoreCase("a")) sistema.atualizarVeiculo(placa, texto("Novo modelo: "));
                        else throw new IllegalArgumentException("Escolha r ou a.");
                        alterou = true;
                        break;
                    case 5:
                        terminal.titulo("Cadastrar cidade");
                        sistema.cadastrarCidade(texto("Nome da nova cidade: ")); alterou = true; break;
                    case 6:
                        terminal.titulo("Cadastrar estrada");
                        sistema.cadastrarEstrada(texto("Origem: "), texto("Destino: "), inteiro("Distância (km inteiros): "));
                        alterou = true;
                        break;
                    case 7:
                        terminal.titulo("Cadastrar cliente");
                        String nome = texto("Nome do cliente: ");
                        String novoLogin = texto("Login: ");
                        String novaSenha = senha();
                        String documento = texto("CPF/CNPJ: ");
                        sistema.cadastrarCliente(nome, novoLogin, novaSenha, documento, texto("Cidade base: "));
                        alterou = true;
                        break;
                    case 8:
                        terminal.usuario(sistema.getUsuarioAtual());
                        terminal.pedidos(sistema.consultarPedidos());
                        break;
                    case 9:
                        terminal.titulo("Simular cotação");
                        terminal.cotacao(sistema.cotarFrete(texto("Origem: "), texto("Destino: "), decimal("Peso (kg): ")));
                        break;
                    case 10:
                        terminal.titulo("Solicitar pedido de frete");
                        PedidoFrete pedido = sistema.solicitarPedido(texto("Origem: "), texto("Destino: "), texto("Placa escolhida na cotação: "), decimal("Peso (kg): "));
                        arquivos.salvar(sistema);
                        terminal.sucesso("Pedido criado e salvo. Veículo reservado.");
                        terminal.pedido(pedido);
                        break;
                    case 11: atualizado = mudarStatus(StatusPedido.PAGO); alterou = atualizado != null; break;
                    case 12: atualizado = mudarStatus(StatusPedido.EM_TRANSITO); alterou = atualizado != null; break;
                    case 13: atualizado = mudarStatus(StatusPedido.ENTREGUE); alterou = atualizado != null; break;
                    case 14: atualizado = mudarStatus(StatusPedido.CANCELADO); alterou = atualizado != null; break;
                    case 15: terminal.relatorio(sistema.consultarRelatorioOperacional()); break;
                    default: terminal.aviso("Opção inválida. Escolha de 0 a 15.");
                }
                if (alterou) {
                    arquivos.salvar(sistema);
                    terminal.sucesso("Operação concluída e salva.");
                    if (atualizado != null) terminal.pedido(atualizado);
                }
            } catch (RegraNegocioException | IllegalArgumentException e) {
                terminal.erro(e instanceof NumberFormatException
                    ? "Digite um número válido. Para decimais, use vírgula ou ponto."
                    : "Operação recusada: " + e.getMessage());
            }
            aguardarLeitura();
        }
    }

    private void cadastrarVeiculo() throws RegraNegocioException {
        terminal.titulo("Cadastrar veículo");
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

    /** Bloqueia a navegação antes de abrir formulários ou pedir dados. */
    private void validarAcesso(int opcao) throws RegraNegocioException {
        if (opcao < 2 || opcao > 15 || opcao == 7) return;
        Usuario usuario = sistema.getUsuarioAtual();
        switch (opcao) {
            case 2, 3, 4, 5, 6, 12, 13, 15:
                if (!usuario.podeGerenciarFrotaEMalha()) throw new RegraNegocioException("Operação exclusiva do gerente.");
                break;
            case 10, 11, 14:
                if (!(usuario instanceof Cliente)) throw new RegraNegocioException("Operação exclusiva de clientes.");
                break;
            default: break;
        }
    }

    private PedidoFrete mudarStatus(StatusPedido status) throws RegraNegocioException {
        Usuario usuario = sistema.getUsuarioAtual();
        boolean operacional = status == StatusPedido.EM_TRANSITO || status == StatusPedido.ENTREGUE;
        if (operacional != usuario.podeGerenciarFrotaEMalha()) {
            throw new RegraNegocioException(operacional ? "Operação exclusiva do gerente." : "Operação exclusiva de clientes.");
        }
        terminal.titulo(switch (status) {
            case PAGO -> "Pagar pedido";
            case EM_TRANSITO -> "Despachar carga";
            case ENTREGUE -> "Confirmar entrega";
            case CANCELADO -> "Cancelar pedido";
            default -> "Atualizar pedido";
        });
        terminal.info(switch (status) {
            case PAGO -> "Selecione um pedido aguardando pagamento.";
            case EM_TRANSITO -> "Somente pedidos pagos podem ser despachados.";
            case ENTREGUE -> "Somente pedidos em trânsito podem ser concluídos.";
            case CANCELADO -> "Cancelamento permitido apenas antes do despacho da carga.";
            default -> "Selecione um pedido disponível para esta ação.";
        });
        var disponiveis = sistema.consultarPedidos().stream().filter(p -> switch (status) {
            case PAGO -> p.getStatus() == StatusPedido.AGUARDANDO_PAGAMENTO;
            case EM_TRANSITO -> p.getStatus() == StatusPedido.PAGO;
            case ENTREGUE -> p.getStatus() == StatusPedido.EM_TRANSITO;
            case CANCELADO -> p.getStatus() == StatusPedido.AGUARDANDO_PAGAMENTO || p.getStatus() == StatusPedido.PAGO;
            default -> false;
        }).toList();
        if (disponiveis.isEmpty()) {
            terminal.aviso("Nenhum pedido disponível para esta ação.");
            return null;
        }
        terminal.pedidos(disponiveis);
        String id = texto("ID completo do pedido: ");
        sistema.alterarStatus(id, status);
        return disponiveis.stream().filter(p -> p.getId().equals(id)).findFirst().orElseThrow();
    }

    private void menu() {
        Usuario usuario = null;
        try { usuario = sistema.getUsuarioAtual(); } catch (RegraNegocioException e) { /* Sessão ainda não iniciada. */ }
        terminal.menu(usuario);
    }

    private void aguardarLeitura() {
        Console console = System.console();
        if (console != null && console.readLine("%s", terminal.pergunta("Pressione Enter para voltar ao menu...")) == null) {
            throw new NoSuchElementException();
        }
    }

    private String texto(String mensagem) {
        Console console = System.console();
        if (console != null) {
            String linha = console.readLine("%s", terminal.pergunta(mensagem));
            if (linha == null) throw new NoSuchElementException();
            return linha.trim();
        }
        System.out.print(terminal.pergunta(mensagem));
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
        char[] caracteres = console.readPassword("%s", terminal.pergunta("Senha (mínimo 6 caracteres): "));
        if (caracteres == null) throw new NoSuchElementException();
        try { return new String(caracteres); } finally { Arrays.fill(caracteres, '\0'); }
    }
}
