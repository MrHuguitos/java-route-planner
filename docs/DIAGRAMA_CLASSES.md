# Diagrama de classes UML

**Visual pronto:** abra [diagrama-classes.html](diagrama-classes.html) no navegador para ampliar e arrastar. A [imagem SVG](diagrama-classes.svg) pode ser exportada ou ampliada sem perder qualidade. Para editar no [Mermaid Live Editor](https://mermaid.live/), cole o conteúdo de [diagrama-classes.mmd](diagrama-classes.mmd).

Multiplicidades representam os objetos do domínio. `SistemaFretes` mantém os registros; cada pedido referencia exatamente um cliente, veículo e rota. O mesmo veículo pode aparecer em muitos pedidos históricos, mas em no máximo um pedido ativo. As cidades de `Rota` são valores imutáveis com os nomes do caminho contratado.

```mermaid
classDiagram
    class Usuario {
        -String id
        -String nome
        -String login
        -String senha
        -PapelUsuario papel
        -String documento
        -String localBase
        +autenticar(String tentativa) boolean
        +ehCliente() boolean
        +podeGerenciarFrotaEMalha() boolean
        +getPapel() PapelUsuario
    }
    class PapelUsuario {
        <<enumeration>>
        CLIENTE
        GERENTE
    }
    class Veiculo {
        <<abstract>>
        -String placa
        -String modelo
        -double capacidadeCargaKg
        -boolean disponivel
        +calcularCustoFrete(Rota rota, double peso) BigDecimal
        #calcularTarifaEspecifica(Rota rota, double peso) BigDecimal
        +alocarParaFrete() void
        +liberarVeiculo() void
        ~atualizarModelo(String modelo) void
    }
    class Motocicleta {
        -int cilindradas
        #calcularTarifaEspecifica(Rota rota, double peso) BigDecimal
    }
    class Carro {
        -int capacidadePortaMalasLitros
        #calcularTarifaEspecifica(Rota rota, double peso) BigDecimal
    }
    class Furgao {
        -double volumeCompartimentoM3
        #calcularTarifaEspecifica(Rota rota, double peso) BigDecimal
    }
    class Caminhao {
        -double volumeBauM3
        -int quantidadeEixos
        #calcularTarifaEspecifica(Rota rota, double peso) BigDecimal
    }
    class PedidoFrete {
        -String id
        -double pesoCargaKg
        -BigDecimal valorFrete
        +transicionar(Usuario ator, StatusPedido destino) void
        +estaAtivo() boolean
        ~restaurar(...) PedidoFrete
    }
    class StatusPedido {
        <<enumeration>>
        AGUARDANDO_PAGAMENTO
        PAGO
        EM_TRANSITO
        ENTREGUE
        CANCELADO
    }
    class Cidade {
        -String nome
        +getNome() String
    }
    class Estrada {
        -int distancia
        +getOrigem() Cidade
        +getDestino() Cidade
    }
    class MalhaRodoviaria {
        -Map conexoes
        +adicionarCidade(Cidade cidade) void
        +adicionarEstrada(Estrada estrada) void
        +existeCidade(String nome) boolean
        +vizinhas(String nome) List
        +listarCidades() List
        +listarEstradas() List
    }
    class Rota {
        -boolean foiEncontrada
        -int distanciaTotal
        +getCaminho() List
        +foiEncontrada() boolean
    }
    class BuscadorRota {
        <<interface>>
        +buscar(MalhaRodoviaria malha, String origem, String destino) Rota
    }
    class BuscadorDijkstra {
        +buscar(MalhaRodoviaria malha, String origem, String destino) Rota
    }
    class Node_Busca {
        -String cidade
        -int distanciaAcumulada
        +compareTo(Node_Busca outro) int
    }
    class Comparable {
        <<interface Java>>
        +compareTo(Object outro) int
    }
    class PlanejadorRotas {
        +planejar(MalhaRodoviaria malha, String origem, String destino) Rota
    }
    class SistemaFretes {
        +cadastrarPrimeiroGerente(GerenteLogistica gerente) void
        +login(String login, String senha) Usuario
        +cadastrarCliente(...) void
        +cadastrarVeiculo(Veiculo veiculo) void
        +listarFrota() List
        +atualizarVeiculo(String placa, String modelo) void
        +removerVeiculo(String placa) void
        +cadastrarCidade(String nome) void
        +cadastrarEstrada(String origem, String destino, int km) void
        +consultarRota(String origem, String destino) Rota
        +simularCotacao(String origem, String destino, double peso) List
        +solicitarPedido(String origem, String destino, String placa, double peso) PedidoFrete
        +alterarStatus(String id, StatusPedido destino) void
        +consultarPedidos() List
        +gerarRelatorioOperacional() String
        +gerarRelatorio() Relatorio
    }
    class GerenciadorArquivos {
        -Path arquivo
        -FileChannel canal
        -FileLock bloqueio
        +existe() boolean
        +salvar(SistemaFretes sistema) void
        +carregar() SistemaFretes
        +close() void
    }
    class AutoCloseable {
        <<interface Java>>
        +close() void
    }
    class LeitorArquivo {
        -String caminho
        +carregar(MalhaRodoviaria malha) void
    }
    class Main {
        -Scanner entrada
        +main(String[] args) void
        -executar() void
    }
    class Terminal {
        -boolean cores
        -int largura
        +menu(Usuario usuario) void
        +cotacao(CotacaoFrete cotacao) void
        +pedidos(List pedidos) void
        +frota(List veiculos) void
        +relatorio(Relatorio relatorio) void
    }
    class CotacaoFrete {
        <<record>>
        +Rota rota
        +double pesoCargaKg
        +List opcoes
    }
    class Opcao {
        <<record interno>>
        +Veiculo veiculo
        +BigDecimal valorFrete
        +String impedimento
        +atende() boolean
    }
    class Relatorio {
        <<abstract>>
        -String id
        -LocalDateTime geradoEm
        -Usuario solicitante
        -List pedidos
        -Map pedidosPorStatus
        +getTitulo() String
        +calcularTotaisFinanceiros() Map
        +calcularIndicadoresOperacionais() Map
        +getPedidosPorStatus() Map
        +getObservacoes() List
    }
    class RelatorioCliente {
        -String clienteId
        +calcularTotaisFinanceiros() Map
        +calcularIndicadoresOperacionais() Map
    }
    class RelatorioGerente {
        -int tamanhoFrota
        -int veiculosAlocados
        +calcularTotaisFinanceiros() Map
        +calcularIndicadoresOperacionais() Map
        +getFaturamento() BigDecimal
        +getVeiculosEmRota() int
    }
    class LinhaPedido {
        <<record interno>>
        +String id
        +String clienteId
        +StatusPedido status
        +BigDecimal valor
    }
    class RelatorioOperacional {
        <<record>>
        +BigDecimal faturamento
        +int veiculosEmRota
        +long veiculosAlocados
        +Map pedidosPorStatus
    }
    class RegraNegocioException {
        +RegraNegocioException(String mensagem)
    }
    class Exception {
        <<Java>>
    }
    class TestesSistema {
        -int verificacoes
        +main(String[] args) void
    }
    class Acao {
        <<interface interna>>
        +executar() void
    }

    Usuario --> "1" PapelUsuario : papel
    Relatorio <|-- RelatorioCliente
    Relatorio <|-- RelatorioGerente
    Relatorio "0..*" --> "1" Usuario : solicitante
    Relatorio "1" *-- "0..*" LinhaPedido : valores capturados
    Relatorio ..> PedidoFrete : captura valores
    RelatorioCliente ..> PedidoFrete : seleciona pedidos próprios
    RelatorioGerente ..> Veiculo : captura ocupação
    LinhaPedido --> "1" StatusPedido : estado capturado
    Veiculo <|-- Motocicleta
    Veiculo <|-- Carro
    Veiculo <|-- Furgao
    Veiculo <|-- Caminhao
    BuscadorRota <|.. BuscadorDijkstra
    Comparable <|.. Node_Busca
    AutoCloseable <|.. GerenciadorArquivos
    Exception <|-- RegraNegocioException

    Usuario "1" <-- "0..*" PedidoFrete : solicitante com papel cliente
    Veiculo "1" <-- "0..*" PedidoFrete : contratado
    PedidoFrete "1" *-- "1" Rota : rota contratada
    PedidoFrete --> "1" StatusPedido : estado
    PedidoFrete ..> Usuario : autoriza transição
    Rota "0..*" o-- "0..*" Cidade : caminho ordenado
    Estrada "0..*" --> "1" Cidade : origem
    Estrada "0..*" --> "1" Cidade : destino
    MalhaRodoviaria "1" *-- "0..*" Estrada : adjacências nos dois sentidos
    MalhaRodoviaria "1" o-- "0..*" Cidade : nomes cadastrados
    PlanejadorRotas "1" --> "1" BuscadorRota : estratégia
    PlanejadorRotas ..> Rota : retorna
    BuscadorDijkstra ..> MalhaRodoviaria : percorre
    BuscadorDijkstra ..> Rota : cria
    BuscadorDijkstra ..> Node_Busca : classe interna na fila
    SistemaFretes "1" *-- "1" MalhaRodoviaria
    SistemaFretes "1" *-- "1" PlanejadorRotas
    SistemaFretes "1" o-- "1..*" Usuario : registros após configuração
    SistemaFretes "1" --> "0..1" Usuario : sessão atual
    SistemaFretes "1" o-- "0..*" Veiculo : frota
    SistemaFretes "1" o-- "0..*" PedidoFrete : histórico
    SistemaFretes ..> RegraNegocioException : lança
    PedidoFrete ..> RegraNegocioException : lança
    Veiculo ..> RegraNegocioException : lança
    Main "1" --> "1" SistemaFretes : controla
    Main "1" *-- "1" Terminal : apresenta
    SistemaFretes ..> CotacaoFrete : calcula
    SistemaFretes ..> Relatorio : gera conforme papel
    SistemaFretes ..> RelatorioCliente : cria para cliente
    SistemaFretes ..> RelatorioGerente : cria para gerente
    SistemaFretes ..> RelatorioOperacional : resumo de compatibilidade
    CotacaoFrete "1" *-- "0..*" Opcao : resultados por veículo
    CotacaoFrete --> "1" Rota : percurso consultado
    Opcao --> "1" Veiculo : avaliado
    RelatorioOperacional ..> StatusPedido : quantidades por estado
    Terminal ..> CotacaoFrete : mostra preços e motivos
    Terminal ..> Relatorio : chama cálculos polimórficos
    Terminal ..> Rota : formata percurso
    Terminal ..> Usuario : mostra sessão e dados
    Terminal ..> PedidoFrete : mostra histórico
    Terminal ..> Veiculo : mostra frota
    Main "1" --> "1" GerenciadorArquivos : persiste alterações
    Main ..> LeitorArquivo : inicializa malha
    GerenciadorArquivos ..> SistemaFretes : salva e reconstrói
    GerenciadorArquivos ..> Usuario : restaura
    GerenciadorArquivos ..> PapelUsuario : recupera perfil
    GerenciadorArquivos ..> Rota : restaura histórico
    GerenciadorArquivos ..> MalhaRodoviaria : reconstrói
    GerenciadorArquivos ..> Cidade : reconstrói
    GerenciadorArquivos ..> Estrada : reconstrói
    GerenciadorArquivos ..> Veiculo : restaura tipo concreto
    GerenciadorArquivos ..> PedidoFrete : restaura e reserva
    LeitorArquivo ..> MalhaRodoviaria : importa
    LeitorArquivo ..> Cidade : cria
    LeitorArquivo ..> Estrada : cria
    TestesSistema ..> SistemaFretes : verifica fluxos
    TestesSistema ..> GerenciadorArquivos : verifica recuperação
    TestesSistema ..> BuscadorDijkstra : verifica menor rota
    TestesSistema ..> Acao : interface interna para recusas
```

`Node_Busca` é uma classe privada estática de `BuscadorDijkstra`, e `Acao` é uma interface funcional privada de `TestesSistema`. Tipos da biblioteca padrão aparecem apenas quando explicam uma implementação de interface ou herança; getters e construtores repetitivos foram omitidos para facilitar a leitura. `Usuario` é concreto e não possui subclasses. `documento` representa CPF/CNPJ ou matrícula, e `localBase` representa cidade base ou hub conforme o papel. São textos, não associações diretas a `Cidade`.

`CotacaoFrete` e `RelatorioOperacional` são records usados para levar resultados à interface; `Opcao` é um record interno de `CotacaoFrete`. Os atributos exibidos nesses records representam seus componentes, acessados por métodos como `rota()` e `faturamento()`. `Terminal` cuida apenas da apresentação, incluindo cores opcionais, sem persistir dados ou decidir permissões. `RelatorioOperacional` é um resumo numérico mantido para compatibilidade; a opção 15 usa a hierarquia `Relatorio`. `LinhaPedido` é um record protegido de `Relatorio` com cópias imutáveis dos valores capturados, sem referência ao pedido mutável.

Restrições adicionais: um veículo tem **0..1 pedidos ativos**, embora admita muitos históricos; cliente só altera seus próprios pedidos e somente em pagamento/cancelamento; gerente só realiza os avanços operacionais previstos. A composição lógica da rota representa o caminho contratado, cujo conteúdo é preservado por cópia imutável.

A segunda situação de polimorfismo está nos cálculos de `RelatorioCliente` e `RelatorioGerente`: a apresentação usa o tipo `Relatorio` e os mesmos métodos, mas recebe valores pessoais ou indicadores globais de acordo com a implementação. A seleção por `PapelUsuario` ocorre ao construir o relatório; não substitui os cálculos polimórficos.
