import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** Fachada das operações: toda entrada do menu passa pela autorização aqui. */
public class SistemaFretes {
    private final MalhaRodoviaria malha;
    private final PlanejadorRotas planejador = new PlanejadorRotas(new BuscadorDijkstra());
    private final Map<String, Usuario> usuarios = new LinkedHashMap<>();
    private final Map<String, Veiculo> frota = new LinkedHashMap<>();
    private final Map<String, PedidoFrete> pedidos = new LinkedHashMap<>();
    private Usuario usuarioAtual;

    public SistemaFretes(MalhaRodoviaria malha) { this.malha = malha; }

    public void cadastrarPrimeiroGerente(GerenteLogistica gerente) throws RegraNegocioException {
        if (!usuarios.isEmpty()) throw new RegraNegocioException("A configuração inicial já foi concluída.");
        adicionarUsuario(gerente);
    }

    public Usuario login(String login, String senha) throws RegraNegocioException {
        usuarioAtual = null;
        for (Usuario usuario : usuarios.values()) {
            if (usuario.getLogin().equals(login.trim().toLowerCase(Locale.ROOT)) && usuario.autenticar(senha)) {
                usuarioAtual = usuario;
                return usuario;
            }
        }
        throw new RegraNegocioException("Login ou senha inválidos.");
    }

    public Usuario getUsuarioAtual() throws RegraNegocioException {
        if (usuarioAtual == null) throw new RegraNegocioException("Realize login primeiro (opção 1).");
        return usuarioAtual;
    }

    private void exigirGerente() throws RegraNegocioException {
        if (!getUsuarioAtual().podeGerenciarFrotaEMalha()) throw new RegraNegocioException("Operação exclusiva do gerente.");
    }

    private Cliente exigirCliente() throws RegraNegocioException {
        if (!(getUsuarioAtual() instanceof Cliente)) throw new RegraNegocioException("Operação exclusiva de clientes.");
        return (Cliente) usuarioAtual;
    }

    public void cadastrarCliente(String nome, String login, String senha, String cpfCnpj, String cidadeBase)
            throws RegraNegocioException {
        // Cadastro público cria apenas Cliente; não existe promoção pelo menu.
        if (!malha.existeCidade(cidadeBase)) throw new RegraNegocioException("Cidade base não cadastrada.");
        adicionarUsuario(new Cliente(UUID.randomUUID().toString(), nome, login, senha, cpfCnpj, cidadeBase));
    }

    public void cadastrarVeiculo(Veiculo veiculo) throws RegraNegocioException {
        exigirGerente();
        adicionarVeiculo(veiculo);
    }

    public List<Veiculo> listarFrota() throws RegraNegocioException {
        exigirGerente();
        return List.copyOf(frota.values());
    }

    public void removerVeiculo(String placa) throws RegraNegocioException {
        exigirGerente();
        Veiculo veiculo = localizarVeiculo(placa);
        if (!veiculo.getDisponivel()) throw new RegraNegocioException("Veículo alocado não pode ser removido.");
        for (PedidoFrete pedido : pedidos.values()) {
            if (pedido.getVeiculo() == veiculo) throw new RegraNegocioException("Veículo possui histórico de pedidos; mantenha seu cadastro.");
        }
        frota.remove(veiculo.getPlaca());
    }

    public void atualizarVeiculo(String placa, String modelo) throws RegraNegocioException {
        exigirGerente();
        Veiculo veiculo = localizarVeiculo(placa);
        if (!veiculo.getDisponivel()) throw new RegraNegocioException("Aguarde a liberação do veículo para atualizar.");
        veiculo.atualizarModelo(modelo);
    }

    public void cadastrarCidade(String nome) throws RegraNegocioException {
        exigirGerente();
        Cidade cidade = new Cidade(nome);
        if (malha.existeCidade(cidade.getNome())) throw new RegraNegocioException("Cidade já cadastrada.");
        malha.adicionarCidade(cidade);
    }

    public void cadastrarEstrada(String origem, String destino, int distancia) throws RegraNegocioException {
        exigirGerente();
        if (!malha.existeCidade(origem) || !malha.existeCidade(destino)) throw new RegraNegocioException("Cadastre as duas cidades antes da estrada.");
        for (Estrada estrada : malha.vizinhas(origem)) {
            if (estrada.getDestino().getNome().equals(destino)) throw new RegraNegocioException("Já existe estrada entre essas cidades.");
        }
        malha.adicionarEstrada(new Estrada(new Cidade(origem), new Cidade(destino), distancia));
    }

    public List<Cidade> listarCidades() { return malha.listarCidades(); }

    public Rota consultarRota(String origem, String destino) throws RegraNegocioException {
        getUsuarioAtual();
        if (!malha.existeCidade(origem)) throw new RegraNegocioException("Cidade de origem não cadastrada: " + origem);
        if (!malha.existeCidade(destino)) throw new RegraNegocioException("Cidade de destino não cadastrada: " + destino);
        Rota rota = planejador.planejar(malha, origem, destino);
        if (!rota.foiEncontrada()) throw new RegraNegocioException("Não há rota entre as cidades informadas.");
        return rota;
    }

    public List<String> simularCotacao(String origem, String destino, double peso) throws RegraNegocioException {
        CotacaoFrete resultado = cotarFrete(origem, destino, peso);
        List<String> linhas = new ArrayList<>();
        linhas.add(resultado.rota().toString());
        for (CotacaoFrete.Opcao opcao : resultado.opcoes()) {
            Veiculo veiculo = opcao.veiculo();
            linhas.add(opcao.atende()
                ? veiculo.getPlaca() + " | " + veiculo.getModelo() + " | R$ " + opcao.valorFrete()
                : veiculo.getPlaca() + " | Não atende: " + opcao.impedimento());
        }
        return linhas;
    }

    public CotacaoFrete cotarFrete(String origem, String destino, double peso) throws RegraNegocioException {
        Rota rota = consultarRota(origem, destino);
        if (!Double.isFinite(peso) || peso <= 0) throw new RegraNegocioException("Peso deve ser finito e positivo.");
        List<CotacaoFrete.Opcao> cotacoes = new ArrayList<>();
        for (Veiculo veiculo : frota.values()) {
            if (!veiculo.getDisponivel()) continue;
            try {
                cotacoes.add(new CotacaoFrete.Opcao(veiculo, veiculo.calcularCustoFrete(rota, peso), null));
            } catch (RegraNegocioException e) {
                cotacoes.add(new CotacaoFrete.Opcao(veiculo, null, e.getMessage()));
            }
        }
        return new CotacaoFrete(rota, peso, cotacoes);
    }

    public synchronized PedidoFrete solicitarPedido(String origem, String destino, String placa, double peso)
            throws RegraNegocioException {
        Cliente cliente = exigirCliente();
        PedidoFrete pedido = new PedidoFrete(UUID.randomUUID().toString(), cliente,
            consultarRota(origem, destino), localizarVeiculo(placa), peso);
        pedidos.put(pedido.getId(), pedido);
        return pedido;
    }

    public List<PedidoFrete> consultarPedidos() throws RegraNegocioException {
        Usuario ator = getUsuarioAtual();
        List<PedidoFrete> visiveis = new ArrayList<>();
        for (PedidoFrete pedido : pedidos.values()) {
            if (ator.podeGerenciarFrotaEMalha() || pedido.getCliente() == ator) visiveis.add(pedido);
        }
        return List.copyOf(visiveis);
    }

    public void alterarStatus(String id, StatusPedido destino) throws RegraNegocioException {
        Usuario ator = getUsuarioAtual();
        PedidoFrete pedido = pedidos.get(id);
        if (pedido == null || (!ator.podeGerenciarFrotaEMalha() && pedido.getCliente() != ator)) {
            throw new RegraNegocioException("Pedido não encontrado para este usuário.");
        }
        pedido.transicionar(ator, destino);
    }

    public String gerarRelatorioOperacional() throws RegraNegocioException {
        RelatorioOperacional relatorio = consultarRelatorioOperacional();
        return "Faturamento (pagos, em trânsito e entregues; cancelados excluídos): R$ " + relatorio.faturamento()
            + "\nVeículos em rota: " + relatorio.veiculosEmRota() + "\nVeículos reservados/alocados: " + relatorio.veiculosAlocados()
            + "\nPedidos por status: " + new EnumMap<>(relatorio.pedidosPorStatus());
    }

    public RelatorioOperacional consultarRelatorioOperacional() throws RegraNegocioException {
        exigirGerente();
        Map<StatusPedido, Integer> totais = new EnumMap<>(StatusPedido.class);
        for (StatusPedido status : StatusPedido.values()) totais.put(status, 0);
        BigDecimal faturamento = BigDecimal.ZERO.setScale(2);
        int emRota = 0;
        for (PedidoFrete pedido : pedidos.values()) {
            totais.put(pedido.getStatus(), totais.get(pedido.getStatus()) + 1);
            if (pedido.getStatus() == StatusPedido.PAGO || pedido.getStatus() == StatusPedido.EM_TRANSITO
                    || pedido.getStatus() == StatusPedido.ENTREGUE) faturamento = faturamento.add(pedido.getValorFrete());
            if (pedido.getStatus() == StatusPedido.EM_TRANSITO) emRota++;
        }
        long alocados = frota.values().stream().filter(v -> !v.getDisponivel()).count();
        return new RelatorioOperacional(faturamento, emRota, alocados, totais);
    }

    private Veiculo localizarVeiculo(String placa) throws RegraNegocioException {
        Veiculo veiculo = frota.get(placa.trim().toUpperCase(Locale.ROOT));
        if (veiculo == null) throw new RegraNegocioException("Veículo não encontrado.");
        return veiculo;
    }

    // Acesso restrito ao pacote para montagem/validação do snapshot, sem sessão persistida.
    MalhaRodoviaria getMalha() { return malha; }
    List<Usuario> usuariosSalvos() { return List.copyOf(usuarios.values()); }
    List<Veiculo> frotaSalva() { return List.copyOf(frota.values()); }
    List<PedidoFrete> pedidosSalvos() { return List.copyOf(pedidos.values()); }

    void adicionarUsuario(Usuario usuario) throws RegraNegocioException {
        if (usuarios.containsKey(usuario.getId()) || usuarios.values().stream()
                .anyMatch(u -> u.getLogin().equals(usuario.getLogin()))) throw new RegraNegocioException("ID ou login duplicado.");
        if (usuario instanceof Cliente) {
            for (Usuario existente : usuarios.values()) {
                if (existente instanceof Cliente && ((Cliente) existente).getCpfCnpj().equals(((Cliente) usuario).getCpfCnpj())) {
                    throw new RegraNegocioException("CPF/CNPJ já cadastrado.");
                }
            }
        }
        usuarios.put(usuario.getId(), usuario);
    }

    void adicionarVeiculo(Veiculo veiculo) throws RegraNegocioException {
        if (frota.containsKey(veiculo.getPlaca())) throw new RegraNegocioException("Placa já cadastrada.");
        frota.put(veiculo.getPlaca(), veiculo);
    }

    void adicionarPedidoRestaurado(PedidoFrete pedido) throws RegraNegocioException {
        if (pedidos.containsKey(pedido.getId())) throw new RegraNegocioException("ID de pedido duplicado.");
        pedidos.put(pedido.getId(), pedido);
    }
}
