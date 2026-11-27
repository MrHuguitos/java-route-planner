import java.io.IOException;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Scanner;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/** Testes de integração sem dependências externas. Execute: java -cp build/classes TestesSistema. */
public class TestesSistema {
    private static int verificacoes;
    @FunctionalInterface private interface Acao { void executar() throws Exception; }

    private static void verificar(boolean condicao, String mensagem) {
        verificacoes++;
        if (!condicao) throw new AssertionError(mensagem);
    }

    private static void recusar(Class<? extends Exception> tipo, Acao acao) throws Exception {
        try { acao.executar(); }
        catch (Exception e) {
            verificar(tipo.isInstance(e), "Exceção esperada: " + tipo + "; recebida: " + e);
            return;
        }
        throw new AssertionError("A operação deveria ter sido recusada: " + tipo);
    }

    public static void main(String[] args) throws Exception {
        Path pasta = Files.createTempDirectory("route-planner-testes-");
        try {
            testarFluxo(pasta);
            testarDijkstraEValidacoes();
            testarTransicoesEConcorrencia();
            testarEntradaERotaRN();
            testarPermissoesAntesDosFormularios();
            testarRelatoriosPolimorficos();
            System.out.println("OK: " + verificacoes + " verificações de regras, autorização, persistência e rotas.");
        } finally {
            // Só os arquivos conhecidos deste teste; não remove diretórios do usuário recursivamente.
            Files.deleteIfExists(pasta.resolve("sistema.txt"));
            Files.deleteIfExists(pasta.resolve("sistema.lock"));
            Files.deleteIfExists(pasta);
        }
    }

    private static void testarFluxo(Path pasta) throws Exception {
        MalhaRodoviaria malha = new MalhaRodoviaria();
        malha.adicionarEstrada(new Estrada(new Cidade("A"), new Cidade("São José; hub, 1"), 10));
        SistemaFretes s = new SistemaFretes(malha);
        Usuario gerente = Usuario.gerente("g", "Gerente", "ADMIN", "senha123", "M1", "Hub A");
        s.cadastrarPrimeiroGerente(gerente);
        recusar(RegraNegocioException.class, () -> s.cadastrarPrimeiroGerente(gerente));
        recusar(RegraNegocioException.class, s::listarFrota);
        recusar(RegraNegocioException.class, () -> s.login("admin", "errada"));
        verificar(s.login("admin", "senha123") == gerente, "Autenticação do gerente.");
        s.cadastrarCidade("Isolada");
        s.cadastrarCidade("Nova");
        s.cadastrarEstrada("A", "Nova", 5);
        recusar(RegraNegocioException.class, () -> s.cadastrarCidade("A"));
        recusar(RegraNegocioException.class, () -> s.cadastrarEstrada("Nova", "A", 6));
        s.cadastrarVeiculo(new Motocicleta("m1", "Moto; entrega, rápida", 40, 160));
        s.cadastrarVeiculo(new Carro("c1", "Carro", 350, 510));
        s.cadastrarVeiculo(new Furgao("f1", "Furgão", 650, 3.3));
        s.cadastrarVeiculo(new Caminhao("t1", "Caminhão", 6000, 35, 3));
        recusar(RegraNegocioException.class, () -> s.cadastrarVeiculo(new Motocicleta("M1", "Duplicado", 40, 160)));
        s.cadastrarVeiculo(new Motocicleta("temp", "Temporária", 40, 160));
        s.atualizarVeiculo("temp", "Modelo atualizado");
        s.removerVeiculo("temp");
        s.cadastrarCliente("Ana", "ana", "senha123", "doc1", "A");
        s.cadastrarCliente("Bia", "bia", "senha456", "doc2", "A");
        recusar(RegraNegocioException.class, () -> s.cadastrarCliente("Outra", "ANA", "senha000", "doc3", "A"));
        recusar(RegraNegocioException.class, () -> s.cadastrarCliente("Outra", "outra", "senha000", "doc1", "A"));
        recusar(RegraNegocioException.class, () -> s.solicitarPedido("A", "Nova", "M1", 10));
        Usuario ana = s.login("ana", "senha123");
        recusar(RegraNegocioException.class, () -> s.cadastrarCidade("Proibida"));
        recusar(RegraNegocioException.class, () -> s.cadastrarEstrada("A", "Nova", 1));
        recusar(RegraNegocioException.class, () -> s.cadastrarVeiculo(new Motocicleta("x1", "Moto", 40, 160)));
        recusar(RegraNegocioException.class, () -> s.removerVeiculo("M1"));
        recusar(RegraNegocioException.class, () -> s.atualizarVeiculo("M1", "Outro"));
        recusar(RegraNegocioException.class, s::listarFrota);
        recusar(RegraNegocioException.class, s::gerarRelatorioOperacional);
        List<String> cotacao = s.simularCotacao("A", "São José; hub, 1", 10);
        verificar(cotacao.stream().anyMatch(c -> c.contains("23.50")), "Tarifa polimórfica de moto.");
        recusar(RegraNegocioException.class, () -> s.solicitarPedido("A", "Isolada", "M1", 10));
        recusar(RegraNegocioException.class, () -> s.solicitarPedido("A", "Nova", "M1", Double.NaN));
        recusar(RegraNegocioException.class, () -> s.solicitarPedido("A", "Nova", "M1", 500));
        PedidoFrete entregue = s.solicitarPedido("A", "São José; hub, 1", "M1", 10);
        verificar(!entregue.getVeiculo().getDisponivel(), "Reserva imediata.");
        recusar(RegraNegocioException.class, () -> s.solicitarPedido("A", "Nova", "M1", 10));
        recusar(RegraNegocioException.class, () -> s.alterarStatus(entregue.getId(), StatusPedido.ENTREGUE));
        recusar(RegraNegocioException.class, () -> s.alterarStatus(entregue.getId(), StatusPedido.EM_TRANSITO));
        s.login("bia", "senha456");
        verificar(s.consultarPedidos().isEmpty(), "Privacidade dos pedidos.");
        recusar(RegraNegocioException.class, () -> s.alterarStatus(entregue.getId(), StatusPedido.PAGO));
        recusar(RegraNegocioException.class, () -> s.alterarStatus(entregue.getId(), StatusPedido.CANCELADO));
        s.login("ana", "senha123");
        s.alterarStatus(entregue.getId(), StatusPedido.PAGO);
        recusar(RegraNegocioException.class, () -> s.alterarStatus(entregue.getId(), StatusPedido.PAGO));
        s.login("admin", "senha123");
        recusar(RegraNegocioException.class, () -> s.removerVeiculo("M1"));
        recusar(RegraNegocioException.class, () -> s.atualizarVeiculo("M1", "Novo"));
        s.alterarStatus(entregue.getId(), StatusPedido.EM_TRANSITO);
        recusar(RegraNegocioException.class, () -> entregue.transicionar(ana, StatusPedido.CANCELADO));
        verificar(s.gerarRelatorioOperacional().contains("Veículos em rota: 1"), "Relatório em trânsito.");
        s.alterarStatus(entregue.getId(), StatusPedido.ENTREGUE);
        verificar(entregue.getVeiculo().getDisponivel(), "Liberação na entrega.");
        recusar(RegraNegocioException.class, () -> entregue.transicionar(ana, StatusPedido.CANCELADO));
        recusar(RegraNegocioException.class, () -> s.removerVeiculo("M1"));
        s.login("ana", "senha123");
        PedidoFrete cancelado = s.solicitarPedido("A", "Nova", "M1", 10);
        s.alterarStatus(cancelado.getId(), StatusPedido.PAGO);
        s.alterarStatus(cancelado.getId(), StatusPedido.CANCELADO);
        verificar(cancelado.getVeiculo().getDisponivel(), "Liberação no cancelamento pago.");
        recusar(RegraNegocioException.class, () -> s.alterarStatus(cancelado.getId(), StatusPedido.PAGO));
        PedidoFrete canceladoAntes = s.solicitarPedido("A", "Nova", "M1", 10);
        s.alterarStatus(canceladoAntes.getId(), StatusPedido.CANCELADO);
        verificar(canceladoAntes.getVeiculo().getDisponivel(), "Cancelamento antes do pagamento.");
        PedidoFrete aguardando = s.solicitarPedido("A", "São José; hub, 1", "M1", 10);
        PedidoFrete pago = s.solicitarPedido("A", "Nova", "C1", 10);
        s.alterarStatus(pago.getId(), StatusPedido.PAGO);
        PedidoFrete emTransito = s.solicitarPedido("A", "Nova", "F1", 10);
        s.alterarStatus(emTransito.getId(), StatusPedido.PAGO);
        s.login("admin", "senha123");
        s.alterarStatus(emTransito.getId(), StatusPedido.EM_TRANSITO);
        BigDecimal faturamentoEsperado = entregue.getValorFrete().add(pago.getValorFrete()).add(emTransito.getValorFrete());
        verificar(s.gerarRelatorioOperacional().contains("R$ " + faturamentoEsperado), "Faturamento exclui cancelados e pendentes.");

        try (GerenciadorArquivos arquivos = new GerenciadorArquivos(pasta)) {
            arquivos.salvar(s);
            recusar(IOException.class, () -> { try (GerenciadorArquivos outro = new GerenciadorArquivos(pasta)) { outro.existe(); } });
        }
        String snapshot = Files.readString(pasta.resolve("sistema.txt"));
        verificar(!snapshot.contains("senha123"), "Senha não salva em texto puro.");
        try (GerenciadorArquivos arquivos = new GerenciadorArquivos(pasta)) {
            SistemaFretes restaurado = arquivos.carregar();
            recusar(RegraNegocioException.class, restaurado::getUsuarioAtual);
            restaurado.login("admin", "senha123");
            verificar(restaurado.listarFrota().size() == 4, "Todos os tipos de veículo recuperados.");
            verificar(restaurado.listarFrota().stream().filter(v -> !v.getDisponivel()).count() == 3, "Reservas recuperadas.");
            verificar(restaurado.listarCidades().stream().anyMatch(c -> c.getNome().equals("Isolada")), "Cidade sem estrada persistida.");
            verificar(restaurado.consultarRota("A", "Nova").getDistanciaTotal() == 5, "Nova estrada persistida.");
            verificar(restaurado.gerarRelatorioOperacional().equals(s.gerarRelatorioOperacional()), "Relatório consistente após reiniciar.");
            restaurado.login("ana", "senha123");
            verificar(restaurado.consultarPedidos().size() == 6, "Histórico completo recuperado.");
            PedidoFrete restauradoPendente = restaurado.consultarPedidos().stream()
                .filter(p -> p.getId().equals(aguardando.getId())).findFirst().orElseThrow();
            verificar(restauradoPendente.getRota().getCaminho().get(1).getNome().equals("São José; hub, 1"), "Acentos e delimitadores preservados.");
            verificar(restauradoPendente.getValorFrete().equals(aguardando.getValorFrete()), "Valor contratado preservado.");
            restaurado.alterarStatus(aguardando.getId(), StatusPedido.CANCELADO);
            verificar(restauradoPendente.getVeiculo().getDisponivel(), "Reserva restaurada pode ser liberada.");
            arquivos.salvar(restaurado);
            recusar(RegraNegocioException.class, () -> restaurado.login("ana", "errada"));
            recusar(RegraNegocioException.class, restaurado::getUsuarioAtual);

            // Arquivo truncado e disponibilidade adulterada devem impedir abertura.
            List<String> linhas = Files.readAllLines(pasta.resolve("sistema.txt"), StandardCharsets.UTF_8);
            Files.write(pasta.resolve("sistema.txt"), linhas.subList(0, linhas.size() - 1), StandardCharsets.UTF_8);
            recusar(IOException.class, arquivos::carregar);
            List<String> adulteradas = new ArrayList<>(linhas);
            for (int i = 0; i < adulteradas.size(); i++) {
                if (adulteradas.get(i).startsWith("VEICULO;")) {
                    String[] campos = adulteradas.get(i).split(";", -1);
                    campos[5] = Base64.getEncoder().encodeToString("false".getBytes(StandardCharsets.UTF_8));
                    adulteradas.set(i, String.join(";", campos));
                    break;
                }
            }
            Files.write(pasta.resolve("sistema.txt"), adulteradas, StandardCharsets.UTF_8);
            recusar(IOException.class, arquivos::carregar);
            Files.write(pasta.resolve("sistema.txt"), linhas, StandardCharsets.UTF_8);
        }
    }

    private static void testarDijkstraEValidacoes() throws Exception {
        MalhaRodoviaria malha = new MalhaRodoviaria();
        malha.adicionarEstrada(new Estrada(new Cidade("A"), new Cidade("B"), 5));
        malha.adicionarEstrada(new Estrada(new Cidade("B"), new Cidade("C"), 3));
        malha.adicionarEstrada(new Estrada(new Cidade("A"), new Cidade("C"), 20));
        malha.adicionarCidade(new Cidade("D"));
        BuscadorRota buscador = new BuscadorDijkstra();
        Rota rota = buscador.buscar(malha, "A", "C");
        verificar(rota.getDistanciaTotal() == 8 && rota.getCaminho().size() == 3, "Dijkstra encontra menor caminho indireto.");
        verificar(buscador.buscar(malha, "C", "A").getDistanciaTotal() == 8, "Estradas bidirecionais.");
        verificar(!buscador.buscar(malha, "A", "D").foiEncontrada(), "Sem caminho.");
        verificar(!buscador.buscar(malha, "X", "D").foiEncontrada(), "Cidade inexistente.");
        verificar(buscador.buscar(malha, "A", "A").getDistanciaTotal() == 0, "Origem igual ao destino.");
        recusar(UnsupportedOperationException.class, () -> rota.getCaminho().clear());
        recusar(IllegalArgumentException.class, () -> new Cidade(" "));
        recusar(IllegalArgumentException.class, () -> new Estrada(new Cidade("A"), new Cidade("B"), -1));
        recusar(RegraNegocioException.class, () -> new Motocicleta("M", "Modelo", Double.NaN, 160));
        recusar(RegraNegocioException.class, () -> new Furgao("F", "Modelo", 650, Double.POSITIVE_INFINITY));
        recusar(RegraNegocioException.class, () -> new Caminhao("T", "Modelo", 6000, Double.NaN, 3));
        recusar(IllegalArgumentException.class, () -> Usuario.cliente("c", "Nome", "login", "123", "doc", "A"));
        MalhaRodoviaria grande = new MalhaRodoviaria();
        new LeitorArquivo("data/malha_1000_cidades.txt").carregar(grande);
        verificar(grande.totalCidades() == 1000, "Importação da malha de mil cidades.");
    }

    private static void testarTransicoesEConcorrencia() throws Exception {
        Usuario dono = Usuario.cliente("d", "Dono", "dono", "senha123", "d1", "A");
        Usuario outro = Usuario.cliente("o", "Outro", "outro", "senha123", "d2", "A");
        Usuario gerente = Usuario.gerente("g", "Gerente", "gerente", "senha123", "m", "A");
        Rota rota = new Rota(true, List.of(new Cidade("A"), new Cidade("B")), 10);
        for (StatusPedido origem : StatusPedido.values()) {
            for (StatusPedido destino : StatusPedido.values()) {
                for (Usuario ator : new Usuario[] {dono, outro, gerente}) {
                    PedidoFrete pedido = new PedidoFrete("p", dono, rota, new Motocicleta("M", "Moto", 40, 160), 10);
                    if (origem == StatusPedido.CANCELADO) pedido.transicionar(dono, StatusPedido.CANCELADO);
                    else {
                        if (origem != StatusPedido.AGUARDANDO_PAGAMENTO) pedido.transicionar(dono, StatusPedido.PAGO);
                        if (origem == StatusPedido.EM_TRANSITO || origem == StatusPedido.ENTREGUE) pedido.transicionar(gerente, StatusPedido.EM_TRANSITO);
                        if (origem == StatusPedido.ENTREGUE) pedido.transicionar(gerente, StatusPedido.ENTREGUE);
                    }
                    boolean permitida = (ator == dono && origem == StatusPedido.AGUARDANDO_PAGAMENTO && destino == StatusPedido.PAGO)
                        || (ator == dono && (origem == StatusPedido.AGUARDANDO_PAGAMENTO || origem == StatusPedido.PAGO) && destino == StatusPedido.CANCELADO)
                        || (ator == gerente && origem == StatusPedido.PAGO && destino == StatusPedido.EM_TRANSITO)
                        || (ator == gerente && origem == StatusPedido.EM_TRANSITO && destino == StatusPedido.ENTREGUE);
                    if (permitida) {
                        pedido.transicionar(ator, destino);
                        verificar(pedido.getStatus() == destino, "Transição válida aplicada.");
                    } else {
                        recusar(RegraNegocioException.class, () -> pedido.transicionar(ator, destino));
                        verificar(pedido.getStatus() == origem, "Recusa mantém estado original.");
                    }
                    verificar(pedido.getVeiculo().getDisponivel() == !pedido.estaAtivo(), "Reserva acompanha estado.");
                }
            }
        }
        Motocicleta compartilhada = new Motocicleta("M", "Moto compartilhada", 40, 160);
        CountDownLatch largada = new CountDownLatch(1);
        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            List<Future<Boolean>> tentativas = new ArrayList<>();
            for (int i = 0; i < 2; i++) {
                String id = "concorrente-" + i;
                tentativas.add(executor.submit(() -> {
                    if (!largada.await(5, TimeUnit.SECONDS)) throw new AssertionError("Tempo de sincronização excedido.");
                    try {
                        new PedidoFrete(id, dono, rota, compartilhada, 10);
                        return true;
                    } catch (RegraNegocioException e) { return false; }
                }));
            }
            largada.countDown();
            int sucessos = 0;
            for (Future<Boolean> tentativa : tentativas) if (tentativa.get(10, TimeUnit.SECONDS)) sucessos++;
            verificar(sucessos == 1, "Somente uma solicitação concorrente reserva o veículo.");
            verificar(!compartilhada.getDisponivel(), "Veículo permanece reservado após disputa.");
        }
        recusar(RegraNegocioException.class, () -> new PedidoFrete("p", dono, rota, null, 10));
    }

    private static void testarEntradaERotaRN() throws Exception {
        String anterior = System.getProperty("stdin.encoding");
        try {
            for (String codificacao : new String[] {"UTF-8", "IBM850", "windows-1252"}) {
                System.setProperty("stdin.encoding", codificacao);
                byte[] bytes = "Macaíba\n".getBytes(java.nio.charset.Charset.forName(codificacao));
                try (Scanner entrada = new Scanner(new ByteArrayInputStream(bytes), Main.charsetEntrada())) {
                    verificar(entrada.nextLine().equals("Macaíba"), "Acento preservado na entrada " + codificacao);
                }
            }
        } finally {
            if (anterior == null) System.clearProperty("stdin.encoding");
            else System.setProperty("stdin.encoding", anterior);
        }
        MalhaRodoviaria malha = new MalhaRodoviaria();
        new LeitorArquivo("data/rn.txt").carregar(malha);
        SistemaFretes sistema = new SistemaFretes(malha);
        sistema.cadastrarPrimeiroGerente(Usuario.gerente("g", "Gerente", "admin", "senha123", "m", "Natal"));
        sistema.login("admin", "senha123");
        sistema.cadastrarVeiculo(new Motocicleta("M1", "Moto", 40, 160));
        sistema.cadastrarVeiculo(new Carro("C1", "Carro", 350, 510));
        Rota rota = sistema.consultarRota("Natal", "Macaíba");
        verificar(rota.getDistanciaTotal() == 35 && rota.getCaminho().size() == 3,
            "Natal -> Parnamirim -> Macaíba: 35 km.");
        List<String> cotacao = sistema.simularCotacao("Natal", "Macaíba", 200);
        verificar(cotacao.stream().anyMatch(c -> c.contains("C1 | Carro | R$ 123.50")), "Carro atende os 200 kg.");
        verificar(cotacao.stream().anyMatch(c -> c.startsWith("M1 | Não atende:")), "Moto recusa os 200 kg.");
        try {
            sistema.consultarRota("Natal", "Macaiba");
            throw new AssertionError("Cidade inexistente deveria ter mensagem própria.");
        } catch (RegraNegocioException e) {
            verificar(e.getMessage().equals("Cidade de destino não cadastrada: Macaiba"),
                "Cidade ausente é distinguida de falta de conexão.");
        }
    }

    private static void testarPermissoesAntesDosFormularios() throws Exception {
        Path pasta = Files.createTempDirectory("route-planner-menu-");
        try {
            MalhaRodoviaria malha = new MalhaRodoviaria();
            malha.adicionarEstrada(new Estrada(new Cidade("Natal"), new Cidade("Macaíba"), 35));
            SistemaFretes sistema = new SistemaFretes(malha);
            sistema.cadastrarPrimeiroGerente(Usuario.gerente("g", "Gerente", "admin", "senha123", "M", "Natal"));
            sistema.cadastrarCliente("Cliente", "cliente", "senha456", "doc1", "Natal");
            try (GerenciadorArquivos arquivos = new GerenciadorArquivos(pasta)) { arquivos.salvar(sistema); }
            byte[] antes = Files.readAllBytes(pasta.resolve("sistema.txt"));

            String cliente = executarMenu(pasta, "1\ncliente\nsenha456\n2\n3\n4\n5\n6\n12\n13\n15\n0\n");
            verificar(cliente.split("Operação exclusiva do gerente\\.", -1).length - 1 == 7,
                "Cliente bloqueado imediatamente nas sete operações de gerente.");
            verificar(!cliente.contains("Tipo (1 moto") && !cliente.contains("> Placa:")
                && !cliente.contains("Nome da nova cidade:") && !cliente.contains("> Origem:"),
                "Operações recusadas não abrem formulários nem consomem os próximos comandos.");
            verificar(!cliente.contains("2  Cadastrar veículo") && !cliente.contains("12 Despachar carga")
                && !cliente.contains("15 Relatório operacional"), "Menu de cliente oculta ações de gerente.");
            verificar(cliente.contains("10 Solicitar frete") && cliente.contains("11 Pagar pedido")
                && cliente.contains("14 Cancelar pedido") && cliente.contains("15 Meu relatório de fretes"), "Menu de cliente mantém suas operações e relatório pessoal.");

            String gerente = executarMenu(pasta, "1\nadmin\nsenha123\n10\n11\n14\n0\n");
            verificar(gerente.split("Operação exclusiva de clientes\\.", -1).length - 1 == 3,
                "Gerente bloqueado nas operações exclusivas de clientes.");
            verificar(!gerente.contains("> Origem:") && !gerente.contains("ID completo do pedido:"),
                "Gerente não preenche pedidos de cliente.");
            verificar(gerente.contains("2  Cadastrar veículo") && gerente.contains("15 Relatório operacional")
                && !gerente.contains("10 Solicitar frete"), "Menu de gerente mostra apenas suas opções.");

            String anonimo = executarMenu(pasta, "2\n3\n4\n5\n6\n8\n9\n10\n11\n12\n13\n14\n15\n0\n");
            verificar(anonimo.split("Realize login primeiro", -1).length - 1 == 13,
                "Sem sessão, todas as operações protegidas exigem login antes dos dados.");
            verificar(!anonimo.contains("8  Meus dados") && !anonimo.contains("9  Simular cotação")
                && anonimo.contains("7  Cadastrar cliente"), "Menu público mostra somente acesso e cadastro.");

            String falha = executarMenu(pasta, "1\nadmin\nsenha123\n1\nadmin\nerrada\n2\n0\n");
            verificar(falha.contains("Login ou senha inválidos.") && falha.contains("Realize login primeiro")
                && !falha.contains("Tipo (1 moto"), "Login inválido retira acesso da sessão anterior.");
            verificar(Arrays.equals(antes, Files.readAllBytes(pasta.resolve("sistema.txt"))),
                "Tentativas de acesso recusadas não alteram a base.");

            String permitido = executarMenu(pasta, "1\nadmin\nsenha123\n2\n1\nTEST1\nMoto teste\n40\n160\n3\n0\n");
            verificar(permitido.contains("Tipo (1 moto") && permitido.contains("TEST1 | Moto teste")
                && permitido.contains("Operação concluída e salva."), "Gerente autorizado continua cadastrando veículos.");
            String cotacao = executarMenu(pasta, "1\ncliente\nsenha456\n9\nNatal\nMacaíba\n10\n0\n");
            verificar(cotacao.contains("Percurso: Natal -> Macaíba") && cotacao.contains("VEÍCULOS QUE ATENDEM (1)"),
                "Cliente autorizado continua cotando fretes.");
        } finally {
            Files.deleteIfExists(pasta.resolve("sistema.txt"));
            Files.deleteIfExists(pasta.resolve("sistema.lock"));
            Files.deleteIfExists(pasta);
        }
    }

    private static void testarRelatoriosPolimorficos() throws Exception {
        MalhaRodoviaria malha = new MalhaRodoviaria();
        malha.adicionarEstrada(new Estrada(new Cidade("A"), new Cidade("B"), 10));
        SistemaFretes sistema = new SistemaFretes(malha);
        Usuario gerente = Usuario.gerente("g", "Gerente", "gerente", "senha123", "M1", "A");
        sistema.cadastrarPrimeiroGerente(gerente);
        sistema.cadastrarCliente("Ana", "ana", "senha123", "doc-a", "A");
        sistema.cadastrarCliente("Bia", "bia", "senha456", "doc-b", "A");
        sistema.login("gerente", "senha123");
        for (int i = 1; i <= 5; i++) sistema.cadastrarVeiculo(new Motocicleta("M" + i, "Moto " + i, 40, 160));
        Usuario ana = sistema.login("ana", "senha123");
        verificar(ana.getClass() == Usuario.class && ana.getPapel() == PapelUsuario.CLIENTE,
            "Cliente é um Usuario concreto identificado pelo enum.");
        PedidoFrete pendente = sistema.solicitarPedido("A", "B", "M1", 10);
        PedidoFrete pago = sistema.solicitarPedido("A", "B", "M2", 10);
        sistema.alterarStatus(pago.getId(), StatusPedido.PAGO);
        PedidoFrete cancelado = sistema.solicitarPedido("A", "B", "M3", 10);
        sistema.alterarStatus(cancelado.getId(), StatusPedido.CANCELADO);
        Relatorio relatorioAna = sistema.gerarRelatorio();
        verificar(relatorioAna instanceof RelatorioCliente && relatorioAna.getTotalPedidos() == 3,
            "Mesmo contrato Relatorio seleciona o relatório pessoal.");
        verificar(relatorioAna.calcularTotaisFinanceiros().get("A pagar").equals(pendente.getValorFrete()),
            "Relatório pessoal calcula valor pendente.");
        verificar(relatorioAna.calcularTotaisFinanceiros().get("Fretes pagos").equals(pago.getValorFrete()),
            "Relatório pessoal soma somente pagamentos elegíveis.");
        verificar(!relatorioAna.calcularTotaisFinanceiros().containsKey("Faturamento")
            && !relatorioAna.calcularIndicadoresOperacionais().containsKey("Reservados / alocados"),
            "Cliente não recebe indicadores globais da operação.");

        Usuario bia = sistema.login("bia", "senha456");
        PedidoFrete pedidoBia = sistema.solicitarPedido("A", "B", "M4", 10);
        sistema.alterarStatus(pedidoBia.getId(), StatusPedido.PAGO);
        Relatorio relatorioBia = sistema.gerarRelatorio();
        verificar(relatorioBia.getTotalPedidos() == 1
            && relatorioBia.calcularTotaisFinanceiros().get("Fretes pagos").equals(pedidoBia.getValorFrete()),
            "Segundo cliente não vê valores ou pedidos da Ana.");
        verificar(relatorioBia.calcularTotaisFinanceiros().get("A pagar").signum() == 0,
            "Pendência da Ana não aparece para Bia.");
        recusar(RegraNegocioException.class, () -> new RelatorioGerente(bia, sistema.pedidosSalvos(), sistema.frotaSalva()));
        recusar(RegraNegocioException.class, () -> new RelatorioCliente(gerente, sistema.pedidosSalvos()));
        recusar(RegraNegocioException.class, () -> new PedidoFrete("invalido", gerente,
            pendente.getRota(), new Motocicleta("X", "Moto", 40, 160), 10));

        sistema.login("gerente", "senha123");
        verificar(gerente.getClass() == Usuario.class && gerente.getPapel() == PapelUsuario.GERENTE,
            "Gerente usa a mesma classe Usuario, com outro papel.");
        Relatorio relatorioGerente = sistema.gerarRelatorio();
        verificar(relatorioGerente instanceof RelatorioGerente && relatorioGerente.getTotalPedidos() == 4,
            "Relatório do gerente inclui todos os clientes.");
        verificar(relatorioGerente.calcularTotaisFinanceiros().get("Faturamento")
            .equals(pago.getValorFrete().add(pedidoBia.getValorFrete())), "Faturamento global usa regras próprias.");
        verificar(relatorioGerente.calcularIndicadoresOperacionais().get("Reservados / alocados") == 3
            && relatorioGerente.calcularIndicadoresOperacionais().get("Veículos disponíveis") == 2,
            "Relatório do gerente calcula ocupação da frota.");
        try (ExecutorService executor = Executors.newFixedThreadPool(4)) {
            List<Future<BigDecimal>> consultas = new ArrayList<>();
            for (int i = 0; i < 24; i++) consultas.add(executor.submit(() ->
                sistema.gerarRelatorio().calcularTotaisFinanceiros().get("Faturamento")));
            for (Future<BigDecimal> consulta : consultas) verificar(consulta.get(10, TimeUnit.SECONDS)
                .equals(pago.getValorFrete().add(pedidoBia.getValorFrete())),
                "Gerações paralelas de leitura não compartilham acumuladores financeiros.");
        }
        sistema.alterarStatus(pago.getId(), StatusPedido.EM_TRANSITO);
        sistema.alterarStatus(pago.getId(), StatusPedido.ENTREGUE);
        verificar(relatorioGerente.getPedidosPorStatus().get(StatusPedido.PAGO) == 2,
            "Relatório já gerado preserva fotografia do instante da geração.");
        verificar(sistema.gerarRelatorio().getPedidosPorStatus().get(StatusPedido.ENTREGUE) == 1,
            "Novo relatório reflete a entrega posterior.");
        recusar(UnsupportedOperationException.class, () -> relatorioAna.getPedidosPorStatus().clear());
        recusar(UnsupportedOperationException.class, () -> relatorioAna.calcularTotaisFinanceiros().clear());

        Path pasta = Files.createTempDirectory("route-planner-papeis-");
        try {
            try (GerenciadorArquivos arquivos = new GerenciadorArquivos(pasta)) {
                arquivos.salvar(sistema);
                SistemaFretes recuperado = arquivos.carregar();
                verificar(recuperado.login("ana", "senha123").getPapel() == PapelUsuario.CLIENTE,
                    "Papel e credencial do cliente restaurados no formato existente.");
                verificar(recuperado.gerarRelatorio().getTotalPedidos() == 3, "Escopo pessoal mantido após reinício.");
                verificar(recuperado.login("gerente", "senha123").getPapel() == PapelUsuario.GERENTE,
                    "Papel e credencial do gerente restaurados.");
                verificar(recuperado.gerarRelatorio().getTotalPedidos() == 4, "Escopo global mantido após reinício.");
            }
            String telaCliente = executarMenu(pasta, "1\nana\nsenha123\n15\n0\n");
            verificar(telaCliente.contains("MEU RELATÓRIO DE FRETES") && telaCliente.contains("A pagar")
                && !telaCliente.contains("Reservados / alocados"), "Menu 15 do cliente usa a implementação pessoal.");
            String telaGerente = executarMenu(pasta, "1\ngerente\nsenha123\n15\n0\n");
            verificar(telaGerente.contains("RELATÓRIO OPERACIONAL") && telaGerente.contains("Faturamento")
                && telaGerente.contains("Reservados / alocados"), "Mesmo menu 15 do gerente usa a implementação global.");
        } finally {
            Files.deleteIfExists(pasta.resolve("sistema.txt"));
            Files.deleteIfExists(pasta.resolve("sistema.lock"));
            Files.deleteIfExists(pasta);
        }
    }

    private static String executarMenu(Path pasta, String entrada) throws Exception {
        String executavel = Path.of(System.getProperty("java.home"), "bin",
            System.getProperty("os.name").startsWith("Windows") ? "java.exe" : "java").toString();
        Process processo = new ProcessBuilder(executavel, "-Dstdin.encoding=UTF-8", "-Dstdout.encoding=UTF-8",
            "-Dstderr.encoding=UTF-8", "-Drouteplanner.cores=nunca", "-cp", System.getProperty("java.class.path"),
            "Main", "data/rn.txt", pasta.toString()).redirectErrorStream(true).start();
        try {
            try (var stdin = processo.getOutputStream()) { stdin.write(entrada.getBytes(StandardCharsets.UTF_8)); }
            String saida = new String(processo.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            if (!processo.waitFor(10, TimeUnit.SECONDS) || processo.exitValue() != 0) {
                throw new AssertionError("A execução do menu falhou: " + saida);
            }
            return saida;
        } finally { processo.destroy(); }
    }
}
