public class GerenteLogistica extends Usuario {
    private final String matricula;
    private final String hubResponsavel;

    public GerenteLogistica(String id, String nome, String login, String senha, String matricula, String hubResponsavel) {
        this(id, nome, login, senha, matricula, hubResponsavel, false);
    }

    GerenteLogistica(String id, String nome, String login, String senha, String matricula, String hubResponsavel, boolean hashSalvo) {
        super(id, nome, login, senha, hashSalvo);
        this.matricula = obrigatorio(matricula, "Matrícula");
        this.hubResponsavel = obrigatorio(hubResponsavel, "Hub responsável");
    }

    @Override public boolean podeGerenciarFrotaEMalha() { return true; }
    public String getMatricula() { return matricula; }
    public String getHubResponsavel() { return hubResponsavel; }
    @Override public String toString() { return super.toString() + " | Matrícula: " + matricula + " | Hub: " + hubResponsavel; }
}
