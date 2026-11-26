import java.math.BigDecimal;
import java.util.Map;

/** Totais operacionais; valores numéricos não dependem da formatação da interface. */
public record RelatorioOperacional(BigDecimal faturamento, int veiculosEmRota,
        long veiculosAlocados, Map<StatusPedido, Integer> pedidosPorStatus) {
    public RelatorioOperacional {
        pedidosPorStatus = Map.copyOf(pedidosPorStatus);
    }
}
