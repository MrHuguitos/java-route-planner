import java.io.PrintStream;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/** Apresentação da CLI. ANSI opcional e linhas ajustadas à largura do terminal. */
public class Terminal {
    private static final String RESET = "\u001B[0m";
    private static final String AZUL = "\u001B[1;36m";
    private static final String VERDE = "\u001B[1;32m";
    private static final String AMARELO = "\u001B[1;33m";
    private static final String VERMELHO = "\u001B[1;31m";
    private static final String FORTE = "\u001B[1m";
    private static final Locale BRASIL = Locale.forLanguageTag("pt-BR");
    private final PrintStream saida;
    private final boolean cores;
    private final int largura;

    public Terminal(PrintStream saida, boolean cores, int largura) {
        this.saida = saida;
        this.cores = cores;
        this.largura = Math.max(48, Math.min(100, largura));
    }

    public static Terminal padrao() {
        String modo = System.getProperty("routeplanner.cores", "auto");
        String term = System.getenv("TERM");
        boolean windows = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
        boolean ansiWindows = Boolean.getBoolean("routeplanner.ansi") || System.getenv("WT_SESSION") != null
            || System.getenv("ANSICON") != null || "ON".equalsIgnoreCase(System.getenv("ConEmuANSI"))
            || (term != null && (term.contains("xterm") || term.contains("cygwin")));
        boolean habilitar = System.getenv("NO_COLOR") == null && !modo.equalsIgnoreCase("nunca")
            && (modo.equalsIgnoreCase("sempre") || (System.console() != null
                && !"dumb".equals(term) && (!windows || ansiWindows)));
        int colunas = 76;
        try {
            colunas = Integer.parseInt(System.getProperty("routeplanner.largura",
                System.getenv("COLUMNS") == null ? "76" : System.getenv("COLUMNS")));
        } catch (NumberFormatException e) { /* Usa a largura padrão. */ }
        return new Terminal(System.out, habilitar, colunas);
    }

    private String cor(String texto, String codigo) { return cores ? codigo + texto + RESET : texto; }

    private static String limpar(String texto) {
        // Nomes cadastrados não podem inserir comandos ANSI ou controles no console.
        return String.valueOf(texto).replaceAll("[\\p{Cc}\\p{Cf}]", " ");
    }

    private List<String> quebrar(String texto, int limite) {
        List<String> linhas = new ArrayList<>();
        String restante = limpar(texto).trim();
        while (restante.length() > limite) {
            int corte = restante.lastIndexOf(' ', limite);
            if (corte < limite / 3) corte = limite;
            linhas.add(restante.substring(0, corte));
            restante = restante.substring(corte).stripLeading();
        }
        linhas.add(restante);
        return linhas;
    }

    private void borda() { saida.println(cor("+" + "-".repeat(largura - 2) + "+", AZUL)); }

    private void linha(String texto, String estilo) {
        for (String parte : quebrar(texto, largura - 4)) {
            saida.println("| " + cor(parte, estilo) + " ".repeat(largura - 3 - parte.length()) + "|");
        }
    }

    private void texto(String texto, String estilo) {
        for (String parte : quebrar(texto, largura - 2)) saida.println("  " + cor(parte, estilo));
    }

    public void titulo(String titulo) {
        saida.println();
        borda();
        linha(titulo.toUpperCase(BRASIL), AZUL);
        borda();
    }

    public void info(String mensagem) { texto(mensagem, ""); }
    public void sucesso(String mensagem) { saida.println(); texto("[OK] " + mensagem, VERDE); }
    public void aviso(String mensagem) { saida.println(); texto("[AVISO] " + mensagem, AMARELO); }
    public void erro(String mensagem) { saida.println(); texto("[ERRO] " + mensagem, VERMELHO); }
    public String pergunta(String mensagem) { return cor("  > " + limpar(mensagem), AZUL); }

    public void campo(String nome, String valor) { texto(nome + ": " + valor, ""); }

    private static String dinheiro(BigDecimal valor) {
        return NumberFormat.getCurrencyInstance(BRASIL).format(valor).replace('\u00A0', ' ');
    }

    private static String numero(double valor) {
        NumberFormat formato = NumberFormat.getNumberInstance(BRASIL);
        formato.setMaximumFractionDigits(2);
        return formato.format(valor);
    }

    private static String caminho(Rota rota) {
        return rota.getCaminho().stream().map(Cidade::getNome).collect(Collectors.joining(" -> "));
    }

    private static String tipo(Veiculo veiculo) {
        if (veiculo instanceof Motocicleta) return "Motocicleta";
        if (veiculo instanceof Carro) return "Carro";
        if (veiculo instanceof Furgao) return "Furgão";
        return "Caminhão";
    }

    private static String nomeStatus(StatusPedido status) {
        return switch (status) {
            case AGUARDANDO_PAGAMENTO -> "Aguardando pagamento";
            case PAGO -> "Pago";
            case EM_TRANSITO -> "Em trânsito";
            case ENTREGUE -> "Entregue";
            case CANCELADO -> "Cancelado";
        };
    }

    private static String corStatus(StatusPedido status) {
        return switch (status) {
            case AGUARDANDO_PAGAMENTO -> AMARELO;
            case PAGO, ENTREGUE -> VERDE;
            case EM_TRANSITO -> AZUL;
            case CANCELADO -> VERMELHO;
        };
    }

    public void menu(Usuario usuario) {
        titulo("Route Planner | Gestão de fretes");
        if (usuario == null) info("Sessão: não autenticado. Entre em 1 ou cadastre um cliente em 7.");
        else campo("Conectado", usuario.getNome() + " | " + (usuario.podeGerenciarFrotaEMalha() ? "Gerente de logística" : "Cliente"));
        info("Exibindo apenas as ações permitidas para esta sessão.");
        if (usuario == null) {
            secaoMenu("ACESSO", "1  Login / trocar usuário", "7  Cadastrar cliente");
        } else {
            secaoMenu("ACESSO", "1  Login / trocar usuário", "7  Cadastrar cliente", "8  Meus dados / pedidos");
            if (usuario.podeGerenciarFrotaEMalha()) {
                secaoMenu("FROTA E MALHA", "2  Cadastrar veículo", "3  Consultar frota", "4  Remover / atualizar veículo",
                    "5  Cadastrar cidade", "6  Cadastrar estrada");
                secaoMenu("CONSULTAS", "9  Simular cotação");
                secaoMenu("OPERAÇÃO", "12 Despachar carga", "13 Confirmar entrega", "15 Relatório operacional");
            } else if (usuario.ehCliente()) {
                secaoMenu("FRETES", "9  Simular cotação", "10 Solicitar frete", "11 Pagar pedido", "14 Cancelar pedido");
                secaoMenu("RELATÓRIOS", "15 Meu relatório de fretes");
            }
        }
        saida.println();
        texto("0  Sair", FORTE);
        saida.println(cor("-".repeat(largura), AZUL));
    }

    private void secaoMenu(String titulo, String... itens) {
        saida.println();
        texto(titulo, AZUL);
        int coluna = (largura - 4) / 2;
        if (largura >= 72) {
            for (int i = 0; i < itens.length; i += 2) {
                String esquerda = itens[i];
                String direita = i + 1 < itens.length ? itens[i + 1] : "";
                saida.println("  " + esquerda + " ".repeat(Math.max(2, coluna - esquerda.length())) + direita);
            }
        } else for (String item : itens) info(item);
    }

    public void usuario(Usuario usuario) {
        titulo("Meus dados");
        campo("Nome", usuario.getNome());
        campo("Login", usuario.getLogin());
        if (usuario.ehCliente()) {
            campo("Perfil", "Cliente");
            campo("CPF/CNPJ", usuario.getDocumento());
            campo("Cidade base", usuario.getLocalBase());
        } else {
            campo("Perfil", "Gerente de logística");
            campo("Matrícula", usuario.getDocumento());
            campo("Hub", usuario.getLocalBase());
        }
    }

    public void cotacao(CotacaoFrete cotacao) {
        titulo("Cotação de frete");
        campo("Percurso", caminho(cotacao.rota()));
        campo("Distância", numero(cotacao.rota().getDistanciaTotal()) + " km");
        campo("Carga", numero(cotacao.pesoCargaKg()) + " kg");
        long aptos = cotacao.opcoes().stream().filter(CotacaoFrete.Opcao::atende).count();
        if (cotacao.opcoes().isEmpty()) {
            aviso("Nenhum veículo está disponível no momento.");
            return;
        }
        if (aptos > 0) {
            saida.println();
            texto("VEÍCULOS QUE ATENDEM (" + aptos + ")", VERDE);
            for (CotacaoFrete.Opcao opcao : cotacao.opcoes()) if (opcao.atende()) {
                Veiculo v = opcao.veiculo();
                borda();
                linha(v.getPlaca() + " | " + v.getModelo() + " (" + tipo(v) + ")", FORTE);
                linha("Frete: " + dinheiro(opcao.valorFrete()), VERDE);
                linha("Capacidade: " + numero(v.getCapacidadeCargaKg()) + " kg", "");
                borda();
            }
        } else aviso("Nenhum veículo disponível atende a esta carga e rota.");
        if (aptos < cotacao.opcoes().size()) {
            saida.println();
            texto("VEÍCULOS QUE NÃO ATENDEM", AMARELO);
            for (CotacaoFrete.Opcao opcao : cotacao.opcoes()) if (!opcao.atende()) {
                info(opcao.veiculo().getPlaca() + " | " + opcao.veiculo().getModelo());
                texto("Motivo: " + opcao.impedimento(), AMARELO);
            }
        }
        saida.println();
        info("Simular não reserva o veículo. A reserva ocorre na opção 10.");
    }

    public void frota(List<Veiculo> veiculos) {
        titulo("Frota de veículos");
        campo("Total", "" + veiculos.size());
        if (veiculos.isEmpty()) { aviso("Nenhum veículo cadastrado."); return; }
        for (Veiculo v : veiculos) {
            saida.println();
            borda();
            linha(v.getPlaca() + " | " + v.getModelo(), FORTE);
            linha("Tipo: " + tipo(v) + " | Capacidade: " + numero(v.getCapacidadeCargaKg()) + " kg", "");
            if (v instanceof Motocicleta moto) linha("Cilindradas: " + moto.getCilindradas(), "");
            if (v instanceof Carro carro) linha("Porta-malas: " + carro.getCapacidadePortaMalasLitros() + " L", "");
            if (v instanceof Furgao furgao) linha("Compartimento: " + numero(furgao.getVolumeCompartimentoM3()) + " m³", "");
            if (v instanceof Caminhao caminhao) linha("Baú: " + numero(caminhao.getVolumeBauM3()) + " m³ | Eixos: " + caminhao.getQuantidadeEixos(), "");
            linha("Situação: " + (v.getDisponivel() ? "Disponível" : "Reservado / alocado"), v.getDisponivel() ? VERDE : AMARELO);
            borda();
        }
    }

    public void pedido(PedidoFrete pedido) {
        borda();
        linha("Pedido: " + pedido.getId(), FORTE);
        linha("Estado: " + nomeStatus(pedido.getStatus()), corStatus(pedido.getStatus()));
        linha("Cliente: " + pedido.getCliente().getNome(), "");
        linha("Veículo: " + pedido.getVeiculo().getPlaca() + " | " + pedido.getVeiculo().getModelo(), "");
        linha("Carga: " + numero(pedido.getPesoCargaKg()) + " kg | Frete: " + dinheiro(pedido.getValorFrete()), VERDE);
        linha("Percurso: " + caminho(pedido.getRota()), "");
        linha("Distância: " + numero(pedido.getRota().getDistanciaTotal()) + " km", "");
        borda();
    }

    public void pedidos(List<PedidoFrete> pedidos) {
        titulo("Pedidos");
        if (pedidos.isEmpty()) { aviso("Nenhum pedido encontrado para este usuário."); return; }
        campo("Total", "" + pedidos.size());
        for (StatusPedido status : StatusPedido.values()) {
            List<PedidoFrete> grupo = pedidos.stream().filter(p -> p.getStatus() == status).toList();
            if (grupo.isEmpty()) continue;
            saida.println();
            texto(nomeStatus(status).toUpperCase(BRASIL) + " (" + grupo.size() + ")", corStatus(status));
            for (PedidoFrete pedido : grupo) pedido(pedido);
        }
    }

    public void relatorio(Relatorio relatorio) {
        titulo(relatorio.getTitulo());
        campo("Solicitante", relatorio.getSolicitante().getNome());
        campo("Gerado em", relatorio.getGeradoEm().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")));
        saida.println();
        // Mesmo contrato, cálculos e escopo diferentes, sem testar subclasses na apresentação.
        relatorio.calcularTotaisFinanceiros().forEach((nome, valor) -> linhaResumo(nome, dinheiro(valor), VERDE));
        relatorio.calcularIndicadoresOperacionais().forEach((nome, valor) -> linhaResumo(nome, "" + valor, AZUL));
        saida.println();
        info("PEDIDOS POR ESTADO");
        for (StatusPedido status : StatusPedido.values()) {
            linhaResumo(nomeStatus(status), "" + relatorio.getPedidosPorStatus().getOrDefault(status, 0), corStatus(status));
        }
        saida.println();
        relatorio.getObservacoes().forEach(this::info);
    }

    private void linhaResumo(String rotulo, String valor, String estilo) {
        String inicio = limpar(rotulo);
        String fim = limpar(valor);
        int pontos = largura - 4 - inicio.length() - fim.length();
        if (pontos < 2) texto(inicio + ": " + fim, estilo);
        else saida.println("  " + inicio + " ".repeat(2) + ".".repeat(pontos - 2) + cor(fim, estilo));
    }
}
