import java.math.BigDecimal;
import java.math.RoundingMode;

public class Carro extends Veiculo {
    private int capacidadePortaMalasLitros;

    public Carro(String placa, String modelo, double capacidadeCargaKg, int capacidadePortaMalasLitros) throws RegraNegocioException {
        if (capacidadeCargaKg <= 150 || capacidadeCargaKg > 450) throw new RegraNegocioException("A capacidade de carga de um carro utilitário deve ser maior que 150 kg e de até 450 kg.");
        if (capacidadePortaMalasLitros < 250) throw new RegraNegocioException("O carro deve possuir porta-malas de no mínimo 250 litros para transporte de pacotes.");

        super(placa, modelo, capacidadeCargaKg);
        this.capacidadePortaMalasLitros = capacidadePortaMalasLitros;
    }

    @Override
    protected BigDecimal calcularTarifaEspecifica(Rota rota, double pesoCargaKg) throws RegraNegocioException {
        int distancia = rota.getDistanciaTotal();

        if (distancia > 350) throw new RegraNegocioException("Carros de passeio são restritos a rotas regionais de até 350 km (Rota atual: " + distancia + " km).");

        BigDecimal taxaBase = new BigDecimal("30.00");
        BigDecimal custoDistancia = new BigDecimal("2.00").multiply(BigDecimal.valueOf(distancia));
        BigDecimal custoPeso = new BigDecimal("0.15").multiply(BigDecimal.valueOf(pesoCargaKg));
        BigDecimal subtotal = taxaBase
            .add(custoDistancia)
            .add(custoPeso);

        if (this.capacidadePortaMalasLitros < 380) subtotal = subtotal.add(new BigDecimal("12.00"));
        else if (this.capacidadePortaMalasLitros >= 450) subtotal = subtotal.multiply(new BigDecimal("0.95"));

        return subtotal.setScale(2, RoundingMode.HALF_UP);
    }

    public double getCapacidadePortaMalasLitros() {
        return capacidadePortaMalasLitros;
    }

    @Override 
    public String toString() {
        return super.toString() + String.format(" | Tipo: Carro de Passeio (Porta-malas: %d L)", capacidadePortaMalasLitros);
    }
}