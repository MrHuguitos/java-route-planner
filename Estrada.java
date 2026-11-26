public class Estrada {
    private final Cidade origem, destino;
    private final int distancia;

    public Estrada(Cidade origem, Cidade destino, int distancia) {
        if (origem == null || destino == null || distancia <= 0) {
            throw new IllegalArgumentException("A estrada exige cidades e distância positiva.");
        }
        if (origem.getNome().equals(destino.getNome())) {
            throw new IllegalArgumentException("A estrada deve conectar cidades diferentes.");
        }
        this.origem = origem;
        this.destino = destino;
        this.distancia = distancia;
    }

    public Cidade getOrigem() {
        return origem;
    }

    public Cidade getDestino() {
        return destino;
    }

    public int getDistancia() {
        return distancia;
    }

    @Override
    public String toString() {
        return origem.getNome() + " --" + distancia + "-- " + destino.getNome();
    }
}
