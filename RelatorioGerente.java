import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class RelatorioGerente extends Relatorio {
    private final int tamanhoFrota;
    private final int veiculosAlocados;

    public RelatorioGerente(Usuario gerente, List<PedidoFrete> pedidos, List<Veiculo> frota) throws RegraNegocioException {
        super(gerente, pedidos, PapelUsuario.GERENTE);
        this.tamanhoFrota = frota.size();
        this.veiculosAlocados = (int) frota.stream().filter(v -> !v.getDisponivel()).count();
    }

    @Override public String getTitulo() { return "Relatório operacional"; }

    @Override public Map<String, BigDecimal> calcularTotaisFinanceiros() {
        Map<String, BigDecimal> totais = new LinkedHashMap<>();
        totais.put("Faturamento", getFaturamento());
        totais.put("Receita aguardando pagamento", somar(p -> p.status() == StatusPedido.AGUARDANDO_PAGAMENTO));
        return java.util.Collections.unmodifiableMap(totais);
    }

    @Override public Map<String, Integer> calcularIndicadoresOperacionais() {
        Map<String, Integer> indicadores = new LinkedHashMap<>();
        indicadores.put("Pedidos de todos os clientes", getTotalPedidos());
        indicadores.put("Veículos em rota", getVeiculosEmRota());
        indicadores.put("Reservados / alocados", veiculosAlocados);
        indicadores.put("Veículos disponíveis", tamanhoFrota - veiculosAlocados);
        return java.util.Collections.unmodifiableMap(indicadores);
    }

    @Override public List<String> getObservacoes() {
        return List.of("Faturamento inclui pagos, em trânsito e entregues de todos os clientes.",
            "Aguardando pagamento e cancelados não entram no faturamento.");
    }

    public BigDecimal getFaturamento() { return somar(p -> foiPago(p.status())); }
    public int getVeiculosEmRota() { return contar(p -> p.status() == StatusPedido.EM_TRANSITO); }
    public int getVeiculosAlocados() { return veiculosAlocados; }
    public int getTamanhoFrota() { return tamanhoFrota; }
}
