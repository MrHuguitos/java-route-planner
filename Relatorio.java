import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

/** Documento calculado a partir de uma fotografia dos pedidos, sem alterar o histórico. */
public abstract class Relatorio {
    private final String id = UUID.randomUUID().toString();
    private final LocalDateTime geradoEm = LocalDateTime.now();
    private final Usuario solicitante;
    private final List<LinhaPedido> pedidos;
    private final Map<StatusPedido, Integer> pedidosPorStatus;

    protected Relatorio(Usuario solicitante, List<PedidoFrete> pedidos, PapelUsuario papelEsperado)
            throws RegraNegocioException {
        if (solicitante == null || solicitante.getPapel() != papelEsperado) {
            throw new RegraNegocioException("Perfil não autorizado para este tipo de relatório.");
        }
        this.solicitante = solicitante;
        this.pedidos = pedidos.stream().map(p -> new LinhaPedido(p.getId(), p.getCliente().getId(),
            p.getStatus(), p.getValorFrete())).toList();
        Map<StatusPedido, Integer> totais = new EnumMap<>(StatusPedido.class);
        for (StatusPedido status : StatusPedido.values()) totais.put(status, 0);
        for (LinhaPedido pedido : this.pedidos) totais.merge(pedido.status(), 1, Integer::sum);
        this.pedidosPorStatus = Map.copyOf(totais);
    }

    protected record LinhaPedido(String id, String clienteId, StatusPedido status, BigDecimal valor) {}

    protected final BigDecimal somar(Predicate<LinhaPedido> filtro) {
        return pedidos.stream().filter(filtro).map(LinhaPedido::valor).reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
    }

    protected final int contar(Predicate<LinhaPedido> filtro) { return (int) pedidos.stream().filter(filtro).count(); }

    protected static boolean foiPago(StatusPedido status) {
        return status == StatusPedido.PAGO || status == StatusPedido.EM_TRANSITO || status == StatusPedido.ENTREGUE;
    }

    public final Map<StatusPedido, Integer> getPedidosPorStatus() {
        return pedidosPorStatus;
    }

    public abstract String getTitulo();
    public abstract Map<String, BigDecimal> calcularTotaisFinanceiros();
    public abstract Map<String, Integer> calcularIndicadoresOperacionais();
    public abstract List<String> getObservacoes();
    public final String getId() { return id; }
    public final LocalDateTime getGeradoEm() { return geradoEm; }
    public final Usuario getSolicitante() { return solicitante; }
    public final int getTotalPedidos() { return pedidos.size(); }
}
