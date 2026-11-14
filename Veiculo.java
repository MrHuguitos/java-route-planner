import java.math.BigDecimal;

public abstract class Veiculo {
    private String placa;
    private String modelo;
    private double capacidadeCargaKg;
    private boolean disponivel;

    public Veiculo(String placa, String modelo, double capacidadeCargaKg) throws RegraNegocioException {
        if (placa == null || placa.trim().isEmpty()) throw new RegraNegocioException("A placa do veículo é obrigatória.");
        if (modelo == null || modelo.trim().isEmpty()) throw new RegraNegocioException("O modelo do veículo é obrigatório.");
        if (capacidadeCargaKg <= 0) throw new RegraNegocioException("A capacidade de carga deve ser maior que zero.");    

        this.placa = placa.trim().toUpperCase();
        this.modelo = modelo.trim();
        this.capacidadeCargaKg = capacidadeCargaKg;
        this.disponivel = true;
    }

    public final BigDecimal calcularCustoFrete(Rota rota, double pesoCargaKg) throws RegraNegocioException {
        if (rota == null || !rota.foiEncontrada()) throw new RegraNegocioException("Não é possível calcular frete para uma rota inválida ou inexistente");
        if (pesoCargaKg <= 0) throw new RegraNegocioException("O peso da carga deve ser maior que zero.");
        if (pesoCargaKg > this.capacidadeCargaKg) {
            throw new RegraNegocioException(
                String.format("A carga de %.2f kg excede a capacidade máxima do veículo %s (%.2f kg).",
                pesoCargaKg, this.placa, this.capacidadeCargaKg)
            );
        }

        return calcularTarifaEspecifica(rota, pesoCargaKg);
    }

    protected abstract BigDecimal calcularTarifaEspecifica(Rota rota, double pesoCargaKg) throws RegraNegocioException;

    public void alocarParaFrete() throws RegraNegocioException {
        if (!this.disponivel) throw new RegraNegocioException("O veículo de placa " + this.placa + " já está alocado em outro frete");

        this.disponivel = false;
    }

    public void liberarVeiculo() {
        this.disponivel = true;
    }

    public String getPlaca() {
        return placa;
    }

    public String getModelo() {
        return modelo;
    }

    public double getCapacidadeCargaKg() {
        return capacidadeCargaKg;
    }

    public boolean getDisponivel() {
        return disponivel;
    }

    @Override 
    public String toString() {
        String status = disponivel ? "Disponível" : "Alocado";

        return String.format("[%s] %s | Cap. Máxima: %.1f kg | Status: %s",
            placa, modelo, capacidadeCargaKg, status
        );
    }
}