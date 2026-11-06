import java.util.Set;
import java.util.HashSet;
import java.util.List;
import java.util.ArrayList;

public class BuscadorDFS implements BuscadorRota {
    private boolean explorar(MalhaRodoviaria malha, String atual, String destino, Set<String> visitadas, List<Cidade> caminho, int[] distancia) {
        visitadas.add(atual);
        caminho.add(new Cidade(atual));

        if (atual.equals(destino)) return true;
        
        for (Estrada estrada : malha.vizinhas(atual)) {
            String vizinho = estrada.getDestino().getNome();

            if (!visitadas.contains(vizinho)) {
                distancia[0] += estrada.getDistancia();

                if (explorar(malha, vizinho, destino, visitadas, caminho, distancia)) return true;

                distancia[0] -= estrada.getDistancia();
            }
        }

        caminho.remove(caminho.size() - 1);
        return false;
    }

    @Override
    public Rota buscar(MalhaRodoviaria malha, String origem, String destino) {
        if (!malha.existeCidade(origem) || !malha.existeCidade(destino)) return new Rota();

        Set<String> visitadas = new HashSet<>();
        List<Cidade> caminho = new ArrayList<>();
        int[] distancia = {0};

        if (explorar(malha, origem, destino, visitadas, caminho, distancia)) return new Rota(true, caminho, distancia[0]);

        return new Rota();
    }
}