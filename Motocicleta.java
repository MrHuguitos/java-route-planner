import java.math.BigDecimal;
import java.math.RoundingMode;

public class Motocicleta extends Veiculo {
    private int cilindradas;

    public Motocicleta(String placa, String modelo, double capacidadeCargaKg, int cilindradas) throws RegraNegocioException {
        super(placa, modelo, capacidadeCargaKg);
        if (capacidadeCargaKg > 150) throw new RegraNegocioException("Uma motocicleta não pode ter capacidade de carga superior a 150 kg.");
        if (cilindradas < 100) throw new RegraNegocioException("A motocicleta deve ter no mínimo 100 cilindradas para realizar fretes.");

        this.cilindradas = cilindradas;
    }

    @Override 
    protected BigDecimal calcularTarifaEspecifica(Rota rota, double pesoCargaKg) throws RegraNegocioException {
        int distancia = rota.getDistanciaTotal();

        if (distancia > 120) throw new RegraNegocioException("Motocicletas são restritas a entregas metropolitanas de até 120 km (Rota atual: " + distancia + " km).");

        BigDecimal taxaBase = new BigDecimal("10.00");
        BigDecimal custoDistancia = new BigDecimal("1.35").multiply(BigDecimal.valueOf(distancia));
        BigDecimal subtotal = taxaBase.add(custoDistancia);

        if (this.cilindradas >= 250) subtotal = subtotal.multiply(new BigDecimal("1.15"));

        return subtotal.setScale(2, RoundingMode.HALF_UP);
    }

    public int getCilindradas() {
        return cilindradas;
    }

    @Override 
    public String toString() {
        return super.toString() + String.format(" | Tipo: Motocicleta (%dcc)", cilindradas);
    }
}
