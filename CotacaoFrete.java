import java.math.BigDecimal;
import java.util.List;

/** Resultado da consulta, separado da forma como o terminal o apresenta. */
public record CotacaoFrete(Rota rota, double pesoCargaKg, List<Opcao> opcoes) {
    public CotacaoFrete {
        opcoes = List.copyOf(opcoes);
    }

    public record Opcao(Veiculo veiculo, BigDecimal valorFrete, String impedimento) {
        public boolean atende() { return impedimento == null; }
    }
}
