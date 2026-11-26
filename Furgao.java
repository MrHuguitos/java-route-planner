import java.math.BigDecimal;
import java.math.RoundingMode;

public class Furgao extends Veiculo {
    private double volumeCompartimentoM3;

    public Furgao(String placa, String modelo, double capacidadeCargaKg, double volumeCompartimentoM3) throws RegraNegocioException {
        super(placa, modelo, capacidadeCargaKg);
        if (capacidadeCargaKg <= 450 || capacidadeCargaKg > 1500) throw new RegraNegocioException("A capacidade de carga do furgão deve ser maior que 450 kg e de até 1.500 kg.");
        if (!Double.isFinite(volumeCompartimentoM3) || volumeCompartimentoM3 < 3.0) throw new RegraNegocioException("O compartimento deve ter volume finito e mínimo de 3,0 m³.");

        this.volumeCompartimentoM3 = volumeCompartimentoM3;
    }

    @Override
    protected BigDecimal calcularTarifaEspecifica(Rota rota, double pesoCargaKg) throws RegraNegocioException {
        int distancia = rota.getDistanciaTotal();

        if (distancia > 700) throw new RegraNegocioException("Furgões utilitários são restritos a rotas inter-regionais de até 700 km (Rota atual: " + distancia + " km).");

        BigDecimal taxaBase = new BigDecimal("55.00");
        BigDecimal custoDistancia = new BigDecimal("2.40").multiply(BigDecimal.valueOf(distancia));
        BigDecimal custoPeso = new BigDecimal("0.07").multiply(BigDecimal.valueOf(pesoCargaKg));
        BigDecimal taxaCubagem = new BigDecimal("6.50").multiply(BigDecimal.valueOf(this.volumeCompartimentoM3));
        BigDecimal taxaInteriorizacao = new BigDecimal("8.00").multiply(BigDecimal.valueOf(rota.getCaminho().size()));

        BigDecimal subtotal = taxaBase
            .add(custoDistancia)
            .add(custoPeso)
            .add(taxaCubagem)
            .add(taxaInteriorizacao);

        if (distancia > 400) subtotal = subtotal.multiply(new BigDecimal("1.10"));

        return subtotal.setScale(2, RoundingMode.HALF_UP);
    }

    public double getVolumeCompartimentoM3() {
        return volumeCompartimentoM3;
    }

    @Override 
    public String toString() {
        return super.toString() + String.format(" | Tipo: Furgão Utilitário (%.1f m³)", volumeCompartimentoM3);
    }
}
