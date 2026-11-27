import java.math.BigDecimal;

public class PedidoFrete {
    private final String id;
    private final Usuario cliente;
    private final Rota rota;
    private final Veiculo veiculo;
    private final double pesoCargaKg;
    private final BigDecimal valorFrete;
    private StatusPedido status;

    public PedidoFrete(String id, Usuario cliente, Rota rota, Veiculo veiculo, double pesoCargaKg)
            throws RegraNegocioException {
        this(id, cliente, rota, veiculo, pesoCargaKg,
            cotar(veiculo, rota, pesoCargaKg), StatusPedido.AGUARDANDO_PAGAMENTO);
        veiculo.alocarParaFrete();
    }

    private static BigDecimal cotar(Veiculo veiculo, Rota rota, double peso) throws RegraNegocioException {
        if (veiculo == null) throw new RegraNegocioException("Selecione um veículo para o pedido.");
        return veiculo.calcularCustoFrete(rota, peso);
    }

    private PedidoFrete(String id, Usuario cliente, Rota rota, Veiculo veiculo, double peso,
            BigDecimal valor, StatusPedido status) throws RegraNegocioException {
        this.id = Usuario.obrigatorio(id, "ID do pedido");
        if (cliente == null || !cliente.ehCliente() || veiculo == null || rota == null || !rota.foiEncontrada()
                || rota.getCaminho().isEmpty() || !Double.isFinite(peso) || peso <= 0
                || valor == null || valor.signum() < 0 || valor.scale() > 2 || status == null) {
            throw new RegraNegocioException("Dados inválidos no pedido.");
        }
        veiculo.calcularCustoFrete(rota, peso);
        this.cliente = cliente;
        this.rota = rota;
        this.veiculo = veiculo;
        this.pesoCargaKg = peso;
        this.valorFrete = valor;
        this.status = status;
    }

    static PedidoFrete restaurar(String id, Usuario cliente, Rota rota, Veiculo veiculo,
            double peso, BigDecimal valor, StatusPedido status) throws RegraNegocioException {
        PedidoFrete pedido = new PedidoFrete(id, cliente, rota, veiculo, peso, valor, status);
        if (pedido.estaAtivo()) veiculo.alocarParaFrete();
        return pedido;
    }

    public synchronized void transicionar(Usuario ator, StatusPedido destino) throws RegraNegocioException {
        boolean dono = ator == cliente;
        boolean gerente = ator != null && ator.podeGerenciarFrotaEMalha();
        boolean permitido = false;
        if (destino == StatusPedido.PAGO) permitido = dono && status == StatusPedido.AGUARDANDO_PAGAMENTO;
        if (destino == StatusPedido.EM_TRANSITO) permitido = gerente && status == StatusPedido.PAGO;
        if (destino == StatusPedido.ENTREGUE) permitido = gerente && status == StatusPedido.EM_TRANSITO;
        if (destino == StatusPedido.CANCELADO) permitido = dono
            && (status == StatusPedido.AGUARDANDO_PAGAMENTO || status == StatusPedido.PAGO);
        if (!permitido) throw new RegraNegocioException("Transição " + status + " -> " + destino + " não permitida para este usuário.");
        status = destino;
        if (!estaAtivo()) veiculo.liberarVeiculo();
    }

    public boolean estaAtivo() { return status != StatusPedido.ENTREGUE && status != StatusPedido.CANCELADO; }
    public String getId() { return id; }
    public Usuario getCliente() { return cliente; }
    public Rota getRota() { return rota; }
    public Veiculo getVeiculo() { return veiculo; }
    public double getPesoCargaKg() { return pesoCargaKg; }
    public BigDecimal getValorFrete() { return valorFrete; }
    public StatusPedido getStatus() { return status; }
    @Override public String toString() {
        return id + " | " + cliente.getNome() + " | " + veiculo.getPlaca() + " | " + pesoCargaKg
            + " kg | R$ " + valorFrete + " | " + status + "\n" + rota;
    }
}
