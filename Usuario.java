import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Locale;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public final class Usuario {
    private final String id;
    private final String nome;
    private final String login;
    private final String senha;
    private final PapelUsuario papel;
    private final String documento;
    private final String localBase;

    public Usuario(String id, String nome, String login, String senha, PapelUsuario papel,
            String documento, String localBase) {
        this(id, nome, login, senha, papel, documento, localBase, false);
    }

    private Usuario(String id, String nome, String login, String senha, PapelUsuario papel,
            String documento, String localBase, boolean hashSalvo) {
        if (papel == null) throw new IllegalArgumentException("Papel do usuário obrigatório.");
        this.id = obrigatorio(id, "ID");
        this.nome = obrigatorio(nome, "Nome");
        this.login = obrigatorio(login, "Login").toLowerCase(Locale.ROOT);
        this.papel = papel;
        this.documento = obrigatorio(documento, papel == PapelUsuario.CLIENTE ? "CPF/CNPJ" : "Matrícula");
        this.localBase = obrigatorio(localBase, papel == PapelUsuario.CLIENTE ? "Cidade base" : "Hub responsável");
        if (hashSalvo) {
            validarHash(senha);
            this.senha = senha;
        } else {
            if (senha == null || senha.length() < 6) {
                throw new IllegalArgumentException("A senha deve ter pelo menos 6 caracteres.");
            }
            byte[] salt = new byte[16];
            new SecureRandom().nextBytes(salt);
            this.senha = Base64.getEncoder().encodeToString(salt) + ":"
                + Base64.getEncoder().encodeToString(derivar(senha, salt));
        }
    }

    static String obrigatorio(String valor, String campo) {
        if (valor == null || valor.trim().isEmpty()) throw new IllegalArgumentException(campo + " obrigatório.");
        return valor.trim();
    }

    private static void validarHash(String hash) {
        if (hash == null) throw new IllegalArgumentException("Credencial inválida.");
        String[] partes = hash.split(":", -1);
        if (partes.length != 2 || Base64.getDecoder().decode(partes[0]).length != 16
                || Base64.getDecoder().decode(partes[1]).length != 32) {
            throw new IllegalArgumentException("Credencial inválida.");
        }
    }

    private static byte[] derivar(String senha, byte[] salt) {
        PBEKeySpec spec = new PBEKeySpec(senha.toCharArray(), salt, 120000, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("PBKDF2 indisponível neste JDK.", e);
        } finally {
            spec.clearPassword();
        }
    }

    public boolean autenticar(String tentativa) {
        if (tentativa == null) return false;
        String[] partes = senha.split(":");
        return MessageDigest.isEqual(Base64.getDecoder().decode(partes[1]),
            derivar(tentativa, Base64.getDecoder().decode(partes[0])));
    }

    public static Usuario cliente(String id, String nome, String login, String senha, String cpfCnpj, String cidadeBase) {
        return new Usuario(id, nome, login, senha, PapelUsuario.CLIENTE, cpfCnpj, cidadeBase);
    }

    public static Usuario gerente(String id, String nome, String login, String senha, String matricula, String hub) {
        return new Usuario(id, nome, login, senha, PapelUsuario.GERENTE, matricula, hub);
    }

    static Usuario restaurar(String id, String nome, String login, String senhaHash, PapelUsuario papel,
            String documento, String localBase) {
        return new Usuario(id, nome, login, senhaHash, papel, documento, localBase, true);
    }

    public boolean ehCliente() { return papel == PapelUsuario.CLIENTE; }
    public boolean podeGerenciarFrotaEMalha() { return papel == PapelUsuario.GERENTE; }
    public PapelUsuario getPapel() { return papel; }
    public String getDocumento() { return documento; }
    public String getLocalBase() { return localBase; }
    public String getId() { return id; }
    public String getNome() { return nome; }
    public String getLogin() { return login; }
    String getSenhaHash() { return senha; }
    @Override public String toString() { return papel + " | " + nome + " | login: " + login; }
}
