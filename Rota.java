import java.util.List;
import java.util.ArrayList;

public class Rota {
    private boolean foiEncontrada;
    private List<Cidade> caminho;
    private int distanciaTotal;

    public Rota() {
        this.foiEncontrada = false;
        this.caminho = new ArrayList<>();
        this.distanciaTotal = 0;
    }

    public Rota(boolean foiEncontrada, List<Cidade> caminho, int distanciaTotal) {
        this.foiEncontrada = foiEncontrada;
        if (caminho == null || distanciaTotal < 0 || (foiEncontrada && caminho.isEmpty())) {
            throw new IllegalArgumentException("Rota inválida.");
        }
        this.caminho = List.copyOf(caminho);
        this.distanciaTotal = distanciaTotal;
    }
    
    public boolean foiEncontrada() {
        return foiEncontrada;
    }

    public List<Cidade> getCaminho() {
        return List.copyOf(caminho);
    }

    public int getDistanciaTotal() {
        return distanciaTotal;
    }

    @Override 
    public String toString() {
        if (!foiEncontrada) return "Nenhuma rota encontrada.";
        
        StringBuilder saida = new StringBuilder("Rota encontrada: \n");

        for (int i = 0; i < caminho.size(); i++) {
            saida.append(caminho.get(i).getNome());
            
            if (i + 1 < caminho.size()) saida.append(" -> ");
        }

        saida.append("\nDistância total: ").append(distanciaTotal).append(" km");
        
        return saida.toString();
    }
}
