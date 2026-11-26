import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

public class BuscadorDijkstra implements BuscadorRota {
    private static class Node_Busca implements Comparable<Node_Busca> {
        private final String cidade;
        private final int distanciaAcumulada;

        public Node_Busca(String cidade, int distanciaAcumulada) {
            this.cidade = cidade;
            this.distanciaAcumulada = distanciaAcumulada;
        }

        @Override
        public int compareTo(Node_Busca outro) {
            return Integer.compare(this.distanciaAcumulada, outro.distanciaAcumulada);
        }
    }

    @Override
    public Rota buscar(MalhaRodoviaria malha, String origem, String destino) {
        if (!malha.existeCidade(origem) || !malha.existeCidade(destino)) return new Rota();

        Map<String, Integer> distancias = new HashMap<>();
        Map<String, String> anteriores = new HashMap<>();
        Set<String> visitadas = new HashSet<>();
        PriorityQueue<Node_Busca> fila = new PriorityQueue<>();

        for (Cidade cidade : malha.listarCidades()) {
            distancias.put(cidade.getNome(), Integer.MAX_VALUE);
        }

        distancias.put(origem, 0);
        fila.add(new Node_Busca(origem, 0));

        while (!fila.isEmpty()) {
            Node_Busca atual = fila.poll();
            String nomeAtual = atual.cidade;

            if (nomeAtual.equals(destino)) break;
            if (visitadas.contains(nomeAtual)) continue;

            visitadas.add(nomeAtual);
            int distanciaAtual = distancias.get(nomeAtual);

            if (distanciaAtual == Integer.MAX_VALUE) continue;

            for (Estrada estrada : malha.vizinhas(nomeAtual)) {
                String vizinho = estrada.getDestino().getNome();

                if (visitadas.contains(vizinho)) continue;

                long soma = (long) distanciaAtual + estrada.getDistancia();
                if (soma >= Integer.MAX_VALUE) continue;
                int novaDistancia = (int) soma;

                if (novaDistancia < distancias.get(vizinho)) {
                    distancias.put(vizinho, novaDistancia);
                    anteriores.put(vizinho, nomeAtual);
                    fila.add(new Node_Busca(vizinho, novaDistancia));
                }
            }
        }

        if (distancias.get(destino) == Integer.MAX_VALUE) return new Rota();

        List<Cidade> caminho = new ArrayList<>();
        String passoAtual = destino;

        while (passoAtual != null) {
            caminho.add(new Cidade(passoAtual));
            passoAtual = anteriores.get(passoAtual);
        }

        Collections.reverse(caminho);

        return new Rota(true, caminho, distancias.get(destino));
    }
}
