public class Cliente extends Usuario {
    private final String cpfCnpj;
    private final String cidadeBase;

    public Cliente(String id, String nome, String login, String senha, String cpfCnpj, String cidadeBase) {
        this(id, nome, login, senha, cpfCnpj, cidadeBase, false);
    }

    Cliente(String id, String nome, String login, String senha, String cpfCnpj, String cidadeBase, boolean hashSalvo) {
        super(id, nome, login, senha, hashSalvo);
        this.cpfCnpj = obrigatorio(cpfCnpj, "CPF/CNPJ");
        this.cidadeBase = obrigatorio(cidadeBase, "Cidade base");
    }

    @Override public boolean podeGerenciarFrotaEMalha() { return false; }
    public String getCpfCnpj() { return cpfCnpj; }
    public String getCidadeBase() { return cidadeBase; }
    @Override public String toString() { return super.toString() + " | CPF/CNPJ: " + cpfCnpj + " | Cidade: " + cidadeBase; }
}
