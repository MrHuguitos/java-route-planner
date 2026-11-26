import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Locale;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public abstract class Usuario {
    private final String id;
    private final String nome;
    private final String login;
    private final String senha;

    protected Usuario(String id, String nome, String login, String senha) {
        this(id, nome, login, senha, false);
    }

    protected Usuario(String id, String nome, String login, String senha, boolean hashSalvo) {
        this.id = obrigatorio(id, "ID");
        this.nome = obrigatorio(nome, "Nome");
        this.login = obrigatorio(login, "Login").toLowerCase(Locale.ROOT);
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

    public abstract boolean podeGerenciarFrotaEMalha();
    public String getId() { return id; }
    public String getNome() { return nome; }
    public String getLogin() { return login; }
    String getSenhaHash() { return senha; }
    @Override public String toString() { return getClass().getSimpleName() + " | " + nome + " | login: " + login; }
}
