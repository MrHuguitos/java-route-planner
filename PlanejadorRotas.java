public class PlanejadorRotas {
    private BuscadorRota buscador;

    public PlanejadorRotas(BuscadorRota buscador) {
        this.buscador = buscador;
    }

    public Rota planejar(MalhaRodoviaria malha, String origem, String destino) {
        return buscador.buscar(malha, origem, destino);
    }
}
