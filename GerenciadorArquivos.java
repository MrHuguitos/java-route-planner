import java.io.IOException;
import java.math.BigDecimal;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Snapshot textual único: evita salvar usuários, frota e pedidos de instantes diferentes. */
public class GerenciadorArquivos implements AutoCloseable {
    private final Path arquivo;
    private final FileChannel canal;
    private final FileLock bloqueio;

    public GerenciadorArquivos(Path diretorio) throws IOException {
        Files.createDirectories(diretorio);
        arquivo = diretorio.resolve("sistema.txt");
        canal = FileChannel.open(diretorio.resolve("sistema.lock"), StandardOpenOption.CREATE, StandardOpenOption.WRITE);
        FileLock obtido;
        try {
            obtido = canal.tryLock();
            if (obtido == null) throw new IOException("Outra instância já utiliza esta pasta de dados.");
        } catch (IOException | OverlappingFileLockException e) {
            canal.close();
            throw new IOException("Não foi possível bloquear a pasta de dados: " + e.getMessage(), e);
        }
        bloqueio = obtido;
    }

    public boolean existe() { return Files.exists(arquivo); }

    private static String codificar(String valor) {
        return Base64.getEncoder().encodeToString(valor.getBytes(StandardCharsets.UTF_8));
    }

    private static String decodificar(String valor) {
        return new String(Base64.getDecoder().decode(valor), StandardCharsets.UTF_8);
    }

    private static String registro(String tipo, String... campos) {
        StringBuilder linha = new StringBuilder(tipo);
        for (String campo : campos) linha.append(';').append(codificar(campo));
        return linha.toString();
    }

    public void salvar(SistemaFretes sistema) throws IOException {
        validarIntegridade(sistema);
        List<String> linhas = new ArrayList<>();
        linhas.add("ROUTE_PLANNER;1");
        for (Cidade cidade : sistema.getMalha().listarCidades()) linhas.add(registro("CIDADE", cidade.getNome()));
        for (Estrada estrada : sistema.getMalha().listarEstradas()) {
            linhas.add(registro("ESTRADA", estrada.getOrigem().getNome(), estrada.getDestino().getNome(), "" + estrada.getDistancia()));
        }
        for (Usuario usuario : sistema.usuariosSalvos()) {
            if (usuario instanceof Cliente) {
                Cliente c = (Cliente) usuario;
                linhas.add(registro("CLIENTE", c.getId(), c.getNome(), c.getLogin(), c.getSenhaHash(), c.getCpfCnpj(), c.getCidadeBase()));
            } else {
                GerenteLogistica g = (GerenteLogistica) usuario;
                linhas.add(registro("GERENTE", g.getId(), g.getNome(), g.getLogin(), g.getSenhaHash(), g.getMatricula(), g.getHubResponsavel()));
            }
        }
        for (Veiculo veiculo : sistema.frotaSalva()) {
            String extra1;
            String extra2 = "";
            if (veiculo instanceof Motocicleta) extra1 = "" + ((Motocicleta) veiculo).getCilindradas();
            else if (veiculo instanceof Carro) extra1 = "" + ((Carro) veiculo).getCapacidadePortaMalasLitros();
            else if (veiculo instanceof Furgao) extra1 = "" + ((Furgao) veiculo).getVolumeCompartimentoM3();
            else if (veiculo instanceof Caminhao) {
                extra1 = "" + ((Caminhao) veiculo).getVolumeBauM3();
                extra2 = "" + ((Caminhao) veiculo).getQuantidadeEixos();
            } else throw new IOException("Tipo de veículo não suportado.");
            linhas.add(registro("VEICULO", veiculo.getClass().getSimpleName(), veiculo.getPlaca(), veiculo.getModelo(),
                "" + veiculo.getCapacidadeCargaKg(), "" + veiculo.getDisponivel(), extra1, extra2));
        }
        for (PedidoFrete pedido : sistema.pedidosSalvos()) {
            List<String> caminho = new ArrayList<>();
            for (Cidade cidade : pedido.getRota().getCaminho()) caminho.add(codificar(cidade.getNome()));
            linhas.add(registro("PEDIDO", pedido.getId(), pedido.getCliente().getId(), pedido.getVeiculo().getPlaca(),
                "" + pedido.getPesoCargaKg(), pedido.getValorFrete().toPlainString(), pedido.getStatus().name(),
                "" + pedido.getRota().getDistanciaTotal(), String.join(",", caminho)));
        }
        linhas.add("FIM;" + (linhas.size() - 1));
        Path temporario = Files.createTempFile(arquivo.getParent(), "snapshot-", ".tmp");
        try {
            Files.write(temporario, linhas, StandardCharsets.UTF_8);
            try (FileChannel saida = FileChannel.open(temporario, StandardOpenOption.WRITE)) { saida.force(true); }
            Files.move(temporario, arquivo, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporario);
        }
    }

    public SistemaFretes carregar() throws IOException {
        List<String> linhas = Files.readAllLines(arquivo, StandardCharsets.UTF_8);
        if (linhas.size() < 2 || !linhas.get(0).equals("ROUTE_PLANNER;1")
                || !linhas.get(linhas.size() - 1).equals("FIM;" + (linhas.size() - 2))) {
            throw new IOException("Snapshot incompleto ou versão inválida: " + arquivo);
        }
        SistemaFretes sistema = new SistemaFretes(new MalhaRodoviaria());
        Map<String, Usuario> usuarios = new HashMap<>();
        Map<String, Veiculo> veiculos = new HashMap<>();
        Map<String, Boolean> disponibilidadeSalva = new HashMap<>();
        for (int i = 1; i < linhas.size() - 1; i++) {
            try {
                String[] partes = linhas.get(i).split(";", -1);
                String tipo = partes[0];
                int esperado;
                switch (tipo) {
                    case "CIDADE": esperado = 2; break;
                    case "ESTRADA": esperado = 4; break;
                    case "CLIENTE": case "GERENTE": esperado = 7; break;
                    case "VEICULO": esperado = 8; break;
                    case "PEDIDO": esperado = 9; break;
                    default: throw new IllegalArgumentException("Registro desconhecido: " + tipo);
                }
                if (partes.length != esperado) throw new IllegalArgumentException("Quantidade de campos inválida.");
                for (int j = 1; j < partes.length; j++) partes[j] = decodificar(partes[j]);
                switch (tipo) {
                    case "CIDADE":
                        if (sistema.getMalha().existeCidade(partes[1])) throw new IllegalArgumentException("Cidade duplicada.");
                        sistema.getMalha().adicionarCidade(new Cidade(partes[1]));
                        break;
                    case "ESTRADA":
                        if (!sistema.getMalha().existeCidade(partes[1]) || !sistema.getMalha().existeCidade(partes[2])) {
                            throw new IllegalArgumentException("Estrada com cidade ausente.");
                        }
                        sistema.getMalha().adicionarEstrada(new Estrada(new Cidade(partes[1]), new Cidade(partes[2]), Integer.parseInt(partes[3])));
                        break;
                    case "CLIENTE": case "GERENTE":
                        Usuario usuario = tipo.equals("CLIENTE")
                            ? new Cliente(partes[1], partes[2], partes[3], partes[4], partes[5], partes[6], true)
                            : new GerenteLogistica(partes[1], partes[2], partes[3], partes[4], partes[5], partes[6], true);
                        sistema.adicionarUsuario(usuario);
                        usuarios.put(usuario.getId(), usuario);
                        break;
                    case "VEICULO":
                        Veiculo veiculo = restaurarVeiculo(partes);
                        sistema.adicionarVeiculo(veiculo);
                        veiculos.put(veiculo.getPlaca(), veiculo);
                        if (!partes[5].equals("true") && !partes[5].equals("false")) throw new IllegalArgumentException("Disponibilidade inválida.");
                        disponibilidadeSalva.put(veiculo.getPlaca(), Boolean.parseBoolean(partes[5]));
                        break;
                    case "PEDIDO":
                        if (!(usuarios.get(partes[2]) instanceof Cliente) || !veiculos.containsKey(partes[3])) {
                            throw new IllegalArgumentException("Cliente ou veículo do pedido ausente.");
                        }
                        List<Cidade> caminho = new ArrayList<>();
                        for (String nome : partes[8].split(",", -1)) caminho.add(new Cidade(decodificar(nome)));
                        Rota rota = new Rota(true, caminho, Integer.parseInt(partes[7]));
                        sistema.adicionarPedidoRestaurado(PedidoFrete.restaurar(partes[1], (Cliente) usuarios.get(partes[2]),
                            rota, veiculos.get(partes[3]), Double.parseDouble(partes[4]), new BigDecimal(partes[5]),
                            StatusPedido.valueOf(partes[6])));
                        break;
                    default: throw new IllegalArgumentException("Registro inválido.");
                }
            } catch (IllegalArgumentException | RegraNegocioException e) {
                throw new IOException("Snapshot inválido na linha " + (i + 1) + ": " + e.getMessage(), e);
            }
        }
        for (Veiculo veiculo : sistema.frotaSalva()) {
            if (veiculo.getDisponivel() != disponibilidadeSalva.get(veiculo.getPlaca())) {
                throw new IOException("Disponibilidade inconsistente com pedidos: " + veiculo.getPlaca());
            }
        }
        validarIntegridade(sistema);
        return sistema;
    }

    private static Veiculo restaurarVeiculo(String[] p) throws RegraNegocioException {
        double capacidade = Double.parseDouble(p[4]);
        switch (p[1]) {
            case "Motocicleta": return new Motocicleta(p[2], p[3], capacidade, Integer.parseInt(p[6]));
            case "Carro": return new Carro(p[2], p[3], capacidade, Integer.parseInt(p[6]));
            case "Furgao": return new Furgao(p[2], p[3], capacidade, Double.parseDouble(p[6]));
            case "Caminhao": return new Caminhao(p[2], p[3], capacidade, Double.parseDouble(p[6]), Integer.parseInt(p[7]));
            default: throw new IllegalArgumentException("Tipo de veículo desconhecido.");
        }
    }

    private static void validarIntegridade(SistemaFretes sistema) throws IOException {
        if (sistema.usuariosSalvos().stream().noneMatch(Usuario::podeGerenciarFrotaEMalha)) throw new IOException("Gerente inicial ausente.");
        for (Usuario usuario : sistema.usuariosSalvos()) {
            if (usuario instanceof Cliente && !sistema.getMalha().existeCidade(((Cliente) usuario).getCidadeBase())) {
                throw new IOException("Cidade base de cliente ausente.");
            }
        }
        Map<Veiculo, Integer> reservas = new HashMap<>();
        for (PedidoFrete pedido : sistema.pedidosSalvos()) {
            if (!sistema.usuariosSalvos().contains(pedido.getCliente()) || !sistema.frotaSalva().contains(pedido.getVeiculo())) {
                throw new IOException("Referência de pedido ausente.");
            }
            if (pedido.estaAtivo()) reservas.merge(pedido.getVeiculo(), 1, Integer::sum);
            List<Cidade> caminho = pedido.getRota().getCaminho();
            long distancia = 0;
            for (int i = 0; i < caminho.size(); i++) {
                String cidade = caminho.get(i).getNome();
                if (!sistema.getMalha().existeCidade(cidade)) throw new IOException("Cidade do histórico ausente.");
                if (i == 0) continue;
                String anterior = caminho.get(i - 1).getNome();
                int trecho = sistema.getMalha().vizinhas(anterior).stream()
                    .filter(e -> e.getDestino().getNome().equals(cidade)).mapToInt(Estrada::getDistancia).min().orElse(-1);
                if (trecho < 0) throw new IOException("Trecho do histórico ausente.");
                distancia += trecho;
            }
            if (distancia != pedido.getRota().getDistanciaTotal()) throw new IOException("Distância do histórico inconsistente.");
        }
        for (Veiculo veiculo : sistema.frotaSalva()) {
            int total = reservas.getOrDefault(veiculo, 0);
            if (total > 1 || veiculo.getDisponivel() != (total == 0)) throw new IOException("Reservas inconsistentes: " + veiculo.getPlaca());
        }
    }

    @Override public void close() throws IOException {
        try { bloqueio.release(); } finally { canal.close(); }
    }
}
