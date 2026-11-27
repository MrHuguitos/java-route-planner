import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class RelatorioCliente extends Relatorio {
    private final String clienteId;

    public RelatorioCliente(Usuario cliente, List<PedidoFrete> pedidos) throws RegraNegocioException {
        super(cliente, pedidos.stream().filter(p -> cliente != null && p.getCliente().getId().equals(cliente.getId())).toList(),
            PapelUsuario.CLIENTE);
        this.clienteId = cliente.getId();
    }

    @Override public String getTitulo() { return "Meu relatório de fretes"; }

    @Override public Map<String, BigDecimal> calcularTotaisFinanceiros() {
        Map<String, BigDecimal> totais = new LinkedHashMap<>();
        totais.put("A pagar", somar(p -> p.status() == StatusPedido.AGUARDANDO_PAGAMENTO));
        totais.put("Fretes pagos", somar(p -> foiPago(p.status())));
        totais.put("Valor de pedidos cancelados", somar(p -> p.status() == StatusPedido.CANCELADO));
        return java.util.Collections.unmodifiableMap(totais);
    }

    @Override public Map<String, Integer> calcularIndicadoresOperacionais() {
        Map<String, Integer> indicadores = new LinkedHashMap<>();
        indicadores.put("Meus pedidos", getTotalPedidos());
        indicadores.put("Fretes ativos", contar(p -> p.status() != StatusPedido.ENTREGUE && p.status() != StatusPedido.CANCELADO));
        indicadores.put("Entregas concluídas", contar(p -> p.status() == StatusPedido.ENTREGUE));
        return java.util.Collections.unmodifiableMap(indicadores);
    }

    @Override public List<String> getObservacoes() {
        return List.of("Este relatório considera somente os seus pedidos.",
            "Fretes pagos exclui cancelados; o pagamento continua sendo simulado.");
    }

    public String getClienteId() { return clienteId; }
}
