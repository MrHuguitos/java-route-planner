import java.math.BigDecimal;
import java.math.RoundingMode;

public class Caminhao extends Veiculo {
    private double volumeBauM3;
    private int quantidadeEixos;

    public Caminhao(String placa, String modelo, double capacidadeCargaKg, double volumeBauM3, int quantidadeEixos) throws RegraNegocioException {
        super(placa, modelo, capacidadeCargaKg);
        if (capacidadeCargaKg <= 1500) throw new RegraNegocioException("Um caminhão de carga deve suportar mais de 1.500 kg.");
        if (!Double.isFinite(volumeBauM3) || volumeBauM3 < 15.0) throw new RegraNegocioException("O baú deve ter volume finito e mínimo de 15,0 m³.");
        if (quantidadeEixos < 2) throw new RegraNegocioException("O caminhão deve possuir pelo menos 2 eixos.");

        this.volumeBauM3 = volumeBauM3;
        this.quantidadeEixos = quantidadeEixos;
    }

    @Override
    protected BigDecimal calcularTarifaEspecifica(Rota rota, double pesoCargaKg) throws RegraNegocioException {
        int distancia = rota.getDistanciaTotal();

        BigDecimal taxaBase = new BigDecimal("120.00");
        BigDecimal valorKm = new BigDecimal("2.80").add(new BigDecimal("0.45").multiply(BigDecimal.valueOf(quantidadeEixos)));
        BigDecimal custoDistancia = valorKm.multiply(BigDecimal.valueOf(distancia));
        BigDecimal custoPeso = new BigDecimal("0.12").multiply(BigDecimal.valueOf(pesoCargaKg));
        BigDecimal taxaEscalaHub = new BigDecimal("15.00").multiply(BigDecimal.valueOf(rota.getCaminho().size()));

        BigDecimal subtotal = taxaBase
            .add(custoDistancia)
            .add(custoPeso)
            .add(taxaEscalaHub);

        if (this.volumeBauM3 > 40.0) subtotal = subtotal.add(new BigDecimal("45.00"));
        if (pesoCargaKg >= (getCapacidadeCargaKg() * 0.70)) subtotal = subtotal.multiply(new BigDecimal("0.90"));
        else subtotal = subtotal.multiply(new BigDecimal("1.12"));

        return subtotal.setScale(2, RoundingMode.HALF_UP);
    }

    public double getVolumeBauM3() {
        return volumeBauM3;
    }

    public int getQuantidadeEixos() {
        return quantidadeEixos;
    }

    @Override 
    public String toString() {
        return super.toString() + String.format(" | Tipo: Caminhão Baú (%d eixos, %.1f m³)", quantidadeEixos, volumeBauM3);
    }
}
