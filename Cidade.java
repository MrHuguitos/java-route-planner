public class Cidade {
    private final String nome;

    public Cidade(String nome) {
        this.nome = Usuario.obrigatorio(nome, "Nome da cidade");
    }
    public String getNome(){
        return nome;
    }

    @Override
    public String toString() {
        return nome;
    }
}
