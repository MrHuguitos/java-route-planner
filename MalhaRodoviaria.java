import java.util.HashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class MalhaRodoviaria {
    private Map<String, List<Estrada>> conexoes;

    public MalhaRodoviaria() {
        this.conexoes = new HashMap<>();
    }

    public void adicionarCidade(Cidade cidade) {
        String nome = cidade.getNome();

        if (!existeCidade(nome)) conexoes.put(nome, new ArrayList<>());
    }

    public void adicionarEstrada(Estrada estrada) {
        Cidade origem = estrada.getOrigem();
        Cidade destino = estrada.getDestino();
        int distancia = estrada.getDistancia();

        adicionarCidade(origem);
        adicionarCidade(destino);

        conexoes.get(origem.getNome()).add(estrada);
        conexoes.get(destino.getNome()).add(new Estrada(destino, origem, distancia));
    }

    public boolean existeCidade(String nome) {
        return conexoes.containsKey(nome);
    }

    public List<Estrada> vizinhas(String nome) {
        if (existeCidade(nome)) return List.copyOf(conexoes.get(nome));

        return new ArrayList<>();
    }

    public List<Cidade> listarCidades() {
        List<Cidade> cidades = new ArrayList<>();

        for (String nome: conexoes.keySet()) {
            cidades.add(new Cidade(nome));
        }

        return cidades;
    }

    public int totalCidades() {
        return conexoes.size();
    }

    public List<Estrada> listarEstradas() {
        List<Estrada> estradas = new ArrayList<>();
        for (List<Estrada> vizinhas : conexoes.values()) {
            for (Estrada estrada : vizinhas) {
                if (estrada.getOrigem().getNome().compareTo(estrada.getDestino().getNome()) < 0) {
                    estradas.add(estrada);
                }
            }
        }
        return List.copyOf(estradas);
    }
}
