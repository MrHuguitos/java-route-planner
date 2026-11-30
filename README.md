# Java Route Planner — Gestão de fretes

Projeto acadêmico em Java para um fluxo de entregas de e-commerce: cotação pela menor rota, reserva de veículo, pagamento simulado, despacho, entrega e cancelamento. Interface de terminal, dois perfis de acesso e persistência em arquivo de texto, sem bibliotecas externas.

Consulte o [resumo do sistema em PDF](output/pdf/resumo-sistema-route-planner.pdf), com o funcionamento, as funcionalidades e a tabela de permissões de cliente e gerente. Esse arquivo é atualizado no mesmo caminho, sem versões antigas duplicadas.

Repositório: [MrHuguitos/java-route-planner](https://github.com/MrHuguitos/java-route-planner).

## Identificação do grupo

| Integrante | Matrícula |
| [Synde Kemylle Ferreira Filgueira de Souza](https://github.com/syndekemylle) | 20250035683 |
| [Camilly de Lima Lins](https://github.com/Camillylins) | 20250028517 |
| [Hugo Araujo](https://github.com/MrHuguitos) | 20250027565 |
| [Lucas Gabriel Mendes da Silva](https://github.com/GabrielMendessDev) | 20250032082 |

Universidade Federal do Rio Grande do Norte
Bacharelado em Tecnologia da Informação
Linguagem de Programação II - Turma 35N34
Professor: Jerffeson Gomes Dutra

## Compilação e execução

Requisito: **JDK 21 ou superior**, com `java` e `javac` da mesma instalação. Java 8 não executa esta versão. Não é necessário Maven ou Gradle. Execute os comandos na raiz do projeto.

```powershell
New-Item -ItemType Directory -Path build/classes -Force | Out-Null
javac -encoding UTF-8 -Xlint:all -d build/classes *.java
java -cp build/classes Main data/rn.txt
```

No Linux/macOS, substitua a primeira linha por `mkdir -p build/classes`. O restante é igual.

No Windows, há também um script que compila e executa. Ele procura primeiro o JDK local em `build/jdk`, depois `JAVA_HOME` e por último o `PATH`:

```powershell
.\executar.ps1
.\executar.ps1 -Malha data/sp.txt -PastaDados data/sessao-sp
.\executar.ps1 -Testes
```

Um JDK 21 foi baixado em `build/jdk` para a validação desta implementação nesta máquina. A pasta `build` é ignorada pelo Git e não acompanha uma cópia limpa do repositório; nessa situação, instale/configure um JDK 21 ou superior.

Se a política do PowerShell bloquear o script, use `powershell -ExecutionPolicy Bypass -File .\executar.ps1` para esta execução ou os comandos manuais acima; não é necessário mudar a política global.

Argumentos opcionais:

```text
java -cp build/classes Main [arquivo_malha] [pasta_dados]
```

- Malha padrão: `data/rn.txt`. Também estão disponíveis `data/sp.txt` e `data/malha_1000_cidades.txt`.
- Pasta padrão: `data/sistema`.
- Na primeira execução, a malha é importada e o programa solicita nome, login, senha (mínimo de seis caracteres), matrícula e hub do primeiro gerente. Quatro veículos de exemplo são cadastrados.
- Nas execuções seguintes, `sistema.txt` é carregado integralmente; a malha inicial não é importada outra vez. Para demonstrar outra malha com dados independentes, use outra pasta de dados.
- Não há senha padrão. O cadastro público da opção 7 cria apenas clientes. Novos gerentes não podem ser criados pelo menu após a configuração inicial.
- A opção 0 e o fim da entrada encerram a aplicação. Cada alteração confirmada já foi salva.

Quando o Java dispõe de um console, a senha é digitada sem eco. Em terminais integrados/entrada redirecionada sem `System.console()`, a leitura usa `Scanner` e pode exibir a digitação.

A leitura interativa usa `Console` também para os demais campos, preservando os acentos na codificação do terminal Windows. Sem console, o `Scanner` segue a propriedade `stdin.encoding` do JDK, com UTF-8 como alternativa. Se uma cidade não estiver cadastrada, a mensagem identifica a origem ou o destino ausente; isso é diferente de duas cidades existentes sem conexão.

### Visualização no terminal

O menu é dividido por assunto, mostra a sessão atual e exibe somente as opções permitidas para o perfil. Sem login, ficam disponíveis entrar, cadastrar cliente e sair. Mesmo que alguém digite o número de uma ação oculta, a permissão é verificada antes de abrir o formulário ou pedir dados. A camada de negócio também mantém suas próprias validações de autorização.

Cotações separam veículos aptos e recusados, com percurso, peso, capacidade e preço em reais. Pedidos aparecem em blocos agrupados por estado, com o ID completo; a frota e o relatório também têm campos separados. Resultados vazios e erros exibem mensagens próprias.

As cores destacam sucessos em verde, avisos em amarelo, erros em vermelho e títulos em ciano. Rótulos acompanham as cores, permitindo a leitura sem elas. Em terminais interativos, pressione Enter após ler o resultado para retornar ao menu; entradas redirecionadas não têm essa pausa.

```powershell
.\executar.ps1                 # Cores automáticas quando suportadas
.\executar.ps1 -Cores nunca    # Saída sem cores
.\executar.ps1 -Cores sempre   # Força cores ANSI
```

No Windows, o script tenta habilitar ANSI apenas durante a execução e restaura o modo anterior ao sair. Sem suporte detectado, a saída automática usa texto simples. A variável `NO_COLOR` desativa as cores. Para executar diretamente com Java, use `-Drouteplanner.cores=sempre` ou `-Drouteplanner.cores=nunca` antes de `-cp`; `-Drouteplanner.largura=76` ajusta a largura (entre 48 e 100 colunas).

## As 15 funcionalidades

| Nº | Funcionalidade | Permissão / comportamento |
| --- | --- | --- |
| 1 | Login / trocar usuário | Autentica gerente ou cliente; tentativa inválida encerra a sessão anterior |
| 2 | Cadastrar veículo | Gerente; motocicleta, carro, furgão ou caminhão |
| 3 | Listar / consultar frota | Gerente; placa, tipo, capacidade, atributos específicos e disponibilidade |
| 4 | Remover / atualizar veículo | Gerente; atualização do modelo; remoção apenas se livre e sem histórico |
| 5 | Cadastrar cidade | Gerente; também permite cidade isolada |
| 6 | Cadastrar estrada | Gerente; duas cidades existentes e distância positiva em km inteiros |
| 7 | Cadastrar cliente | Público; nome, login, senha, CPF/CNPJ e cidade base |
| 8 | Consultar meus dados / pedidos | Cliente vê somente seus pedidos; gerente vê todos para operação |
| 9 | Simular cotação | Usuário autenticado; Dijkstra e tarifas polimórficas dos veículos livres |
| 10 | Solicitar frete | Cliente; escolhe placa e reserva imediatamente o veículo |
| 11 | Pagar frete | Cliente proprietário; pagamento simulado |
| 12 | Despachar carga | Gerente; somente pedido pago |
| 13 | Confirmar entrega | Gerente; somente pedido em trânsito; libera veículo |
| 14 | Cancelar pedido | Cliente proprietário; antes do trânsito; libera veículo |
| 15 | Gerar relatório por perfil | Cliente: somente seus fretes e valores. Gerente: faturamento global e ocupação da frota |

As operações **9 a 15** são as sete funcionalidades de negócio além dos cadastros e consultas básicos. A autorização é verificada por `SistemaFretes`, independentemente do texto exibido no menu; `PedidoFrete` também valida o ator em cada transição.

## Usuários e polimorfismo nos relatórios

`Usuario` reúne identificação, credencial, documento e local base. O enum `PapelUsuario` identifica o perfil; autorizar uma ação por enum é uma decisão de acesso, não o exemplo de polimorfismo apresentado na atividade.

O segundo exemplo de polimorfismo está na hierarquia própria de relatórios:

- `Relatorio` é abstrata e define `calcularTotaisFinanceiros()` e `calcularIndicadoresOperacionais()`.
- `RelatorioCliente` seleciona somente pedidos do solicitante. Calcula valores a pagar, fretes pagos, valores cancelados, pedidos ativos e entregas concluídas. Guarda o identificador do cliente.
- `RelatorioGerente` usa todos os pedidos e a fotografia da frota. Calcula faturamento, receita aguardando pagamento, veículos em rota, alocados e disponíveis. Guarda tamanho e ocupação da frota.

Na opção **15**, `SistemaFretes.gerarRelatorio()` seleciona a implementação conforme o papel. `Terminal.relatorio(Relatorio)` chama os mesmos métodos da abstração, sem testar subclasses. A execução escolhe as regras concretas; a diferença envolve escopo e cálculos, não apenas o título ou a impressão.

```java
Relatorio relatorio = sistema.gerarRelatorio();
relatorio.calcularTotaisFinanceiros();
relatorio.calcularIndicadoresOperacionais();
```

O primeiro exemplo permanece nas subclasses de `Veiculo`, com tarifas e restrições específicas. Cada relatório recebe ID, data/hora e valores imutáveis dos pedidos no instante da geração. Uma mudança posterior de estado exige gerar outro relatório. Relatórios são consultas derivadas; não são salvos como novos pedidos.

Para a contagem mínima, há dez classes concretas do domínio sem depender de serviços, enums ou records: `Usuario`, `Cidade`, `Estrada`, `MalhaRodoviaria`, `Rota`, `PedidoFrete`, `Motocicleta`, `Carro`, `Furgao` e `Caminhao`. `MalhaRodoviaria` é o objeto de domínio que mantém as cidades e ligações do grafo. A hierarquia de relatórios e `Veiculo` acrescenta outras classes próprias.

## Regras de negócio implementadas

- `Usuario` é uma classe concreta, sem subclasses. `PapelUsuario` define `CLIENTE` ou `GERENTE`. Documento representa CPF/CNPJ para cliente e matrícula para gerente; local base representa cidade ou hub. O papel não pode ser alterado pelo menu. Login único, sem distinção entre maiúsculas/minúsculas; CPF/CNPJ textual único entre clientes.
- Senhas são armazenadas como hash PBKDF2-HMAC-SHA256 (120.000 iterações, salt aleatório de 16 bytes e chave de 256 bits). Base64 no arquivo serve apenas para codificar campos, não para proteger dados cadastrais.
- Cada pedido tem ID UUID, um cliente, uma rota imutável, um veículo, peso positivo e finito e valor em `BigDecimal`, com duas casas nas cotações.
- O veículo é reservado **na criação**, ainda em `AGUARDANDO_PAGAMENTO`, e permanece ocupado até a entrega ou cancelamento. Uma segunda reserva falha. A alocação é sincronizada no objeto `Veiculo`.
- Pagar novamente, repetir despacho/entrega, pular etapas, reabrir pedido terminal e cancelar em trânsito ou depois da entrega são operações recusadas.
- Peso e capacidade não aceitam `NaN`, infinito, zero ou negativos. Excesso de peso e limites específicos dos veículos impedem a contratação.
- Estradas são bidirecionais, com distância positiva. O cadastro interativo rejeita duplicatas entre o mesmo par de cidades. Cidades usam o nome exato, incluindo acentos e maiúsculas/minúsculas.
- Dijkstra devolve uma rota inexistente para cidades ausentes ou desconectadas. A soma de distâncias é protegida contra estouro de `int`; rotas com distância a partir de `Integer.MAX_VALUE` km não são representadas. Origem igual ao destino gera rota de zero km, ainda sujeita à taxa do veículo.
- Atualização de veículo modifica apenas o modelo, quando livre. Placa, capacidade e atributos tarifários permanecem estáveis. O histórico mantém referências ao cadastro; o nome do modelo exibido acompanha sua atualização.
- Veículo citado em qualquer pedido, inclusive terminal, não pode ser excluído. Exclusão de cidades/estradas não é oferecida, preservando as referências do histórico.
- O relatório do gerente soma valores de `PAGO`, `EM_TRANSITO` e `ENTREGUE`. Exclui pendentes e cancelados. “Em rota” conta `EM_TRANSITO`; “reservados/alocados” inclui também reservas e pedidos pagos.

| Tipo | Capacidade | Restrição adicional de rota |
| --- | --- | --- |
| Motocicleta | Até 150 kg | Até 120 km; mínimo 100 cilindradas |
| Carro | Acima de 150 até 450 kg | Até 350 km; porta-malas mínimo 250 L |
| Furgão | Acima de 450 até 1.500 kg | Até 700 km; compartimento mínimo 3 m³ |
| Caminhão | Acima de 1.500 kg | Baú mínimo 15 m³ e pelo menos dois eixos |

As fórmulas tarifárias existentes foram preservadas em cada subclasse de `Veiculo`.

### Máquina de estados

```mermaid
stateDiagram-v2
    [*] --> AGUARDANDO_PAGAMENTO: cliente solicita / reserva veículo
    AGUARDANDO_PAGAMENTO --> PAGO: proprietário paga
    PAGO --> EM_TRANSITO: gerente despacha
    EM_TRANSITO --> ENTREGUE: gerente confirma / libera veículo
    AGUARDANDO_PAGAMENTO --> CANCELADO: proprietário cancela / libera veículo
    PAGO --> CANCELADO: proprietário cancela / libera veículo
    ENTREGUE --> [*]
    CANCELADO --> [*]
```

## Persistência e recuperação

`GerenciadorArquivos` mantém **um snapshot textual UTF-8** em `pasta_dados/sistema.txt`. O cabeçalho `ROUTE_PLANNER;1` identifica a versão. Cada linha tem um tipo e campos separados por `;`, com os valores codificados em Base64 para preservar acentos, delimitadores e quebras de linha. A última linha `FIM;N` contém a quantidade de registros, permitindo detectar truncamento.

| Registro | Dados salvos, na ordem |
| --- | --- |
| `CIDADE` | Nome (inclui cidades sem estradas) |
| `ESTRADA` | Origem, destino, distância; uma linha por ligação bidirecional |
| `CLIENTE` | ID, nome, login, hash/salt da senha, CPF/CNPJ, cidade base |
| `GERENTE` | ID, nome, login, hash/salt da senha, matrícula, hub |
| `VEICULO` | Tipo concreto, placa, modelo, capacidade, disponibilidade, atributo específico, segundo atributo (eixos, apenas caminhão) |
| `PEDIDO` | ID, ID do cliente, placa, peso, valor contratado, status, distância contratada, caminho contratado |

As etiquetas `CLIENTE` e `GERENTE` no formato do arquivo representam valores de `PapelUsuario`, não subclasses. O formato anterior continua legível e os usuários existentes mantêm ID, credencial, documento e local base.

O caminho do pedido usa nomes também codificados em Base64, separados por vírgulas, dentro do último campo. Rota e valor são recuperados do histórico, sem recalcular a menor rota ou substituir o preço pela tarifa atual.

Na leitura, os objetos são reconstruídos na ordem malha → usuários → frota → pedidos. Pedidos ativos refazem a reserva; a disponibilidade reconstruída deve coincidir com a gravada. São validados tipos, campos, referências, identificadores, status, trechos/distância das rotas e exclusividade da reserva. Arquivo inválido interrompe a inicialização e não é substituído por uma base vazia.

Na escrita, o snapshot completo é gravado em arquivo temporário na mesma pasta, sincronizado e movido atomicamente sobre `sistema.txt`. Se o sistema de arquivos não oferecer movimentação atômica, a gravação falha. A sessão mantém um bloqueio em `sistema.lock`, impedindo duas instâncias de modificar a mesma base. O arquivo de lock pode continuar no disco após o encerramento; o bloqueio efetivo é liberado pelo sistema operacional.

Uma falha de gravação encerra o programa antes de aceitar outras operações. A última alteração em memória pode não ter sido persistida; a aplicação não anuncia sucesso antes da gravação. Mantenha cópias de segurança do snapshot para recuperação de exclusão manual ou falha de disco. Arquivos de dados e de compilação são ignorados pelo Git.

## Casos de uso do sistema

| Caso de uso | Ator | Fluxo e resultado | Alternativa / impedimento |
| --- | --- | --- | --- |
| UC01 - Autenticar / trocar usuário | Cliente ou gerente | Informa login e senha; o sistema verifica a credencial, identifica o papel e monta o menu permitido | Credencial inválida encerra a sessão anterior |
| UC02 - Gerenciar frota | Gerente | Cadastra, consulta, altera modelo ou remove veículo; a alteração confirmada é salva | Capacidade incompatível, placa duplicada, veículo alocado ou com histórico impedem as operações correspondentes |
| UC03 - Ampliar a malha | Gerente | Cadastra cidades e estradas bidirecionais; novas ligações entram nas buscas seguintes | Estrada exige duas cidades cadastradas; duplicação do par é recusada |
| UC04 - Cotar frete | Autenticado | Informa origem, destino e peso; Dijkstra calcula a menor distância e cada veículo aplica sua tarifa | Cidade ausente, falta de conexão ou capacidade/distância incompatível gera explicação |
| UC05 - Solicitar entrega | Cliente | Escolhe placa, rota e peso; `PedidoFrete` fixa o valor, reserva o veículo e aguarda pagamento | Veículo ocupado ou carga incompatível é recusado antes da criação |
| UC06 - Pagar pedido | Cliente proprietário | Confirma o pagamento simulado de um pedido aguardando pagamento | Outro cliente não tem acesso; pagamento repetido é recusado |
| UC07 - Operar entrega | Gerente | Despacha pedido pago; depois confirma entrega e libera o veículo | É proibido pular etapas ou repetir conclusão |
| UC08 - Cancelar pedido | Cliente proprietário | Cancela antes do trânsito e libera o veículo | Em trânsito, entregue ou pertencente a outro cliente: cancelamento recusado |
| UC09 - Consultar relatório | Cliente ou gerente | A mesma opção 15 gera `RelatorioCliente` com dados pessoais ou `RelatorioGerente` com totais globais | Sem login não há relatório; cliente não pode solicitar a implementação gerencial |

## Roteiro para apresentação

1. Execute usando uma pasta nova, por exemplo `java -cp build/classes Main data/rn.txt data/apresentacao`, e cadastre o gerente.
2. Use 1 para entrar como gerente, 3 para consultar a frota e 5/6 para adicionar uma cidade e sua estrada.
3. Use 7 para criar dois clientes com cidade base `Natal`. Use 1 para entrar como o primeiro.
4. Em 9, cote `Natal` → `Parnamirim`, peso `10`. Em 10, solicite o frete usando `ABC1D23`. Copie o ID completo exibido.
5. Tente criar outro pedido para a mesma moto: a reserva é recusada. Entre como o segundo cliente e confira em 8 que o pedido não é exibido.
6. Volte ao primeiro cliente e pague em 11. Entre como gerente, consulte 8 e despache em 12.
7. Tente cancelar como cliente em 14: a operação é recusada. Entre como gerente, confirme em 13 e consulte 3/15 para verificar a liberação e o relatório.
8. Crie outro pedido e cancele antes do trânsito para demonstrar o desvio de estado.
9. Saia com 0 e execute novamente com a mesma pasta. Autentique-se e mostre o histórico em 8 e o relatório em 15.

## Testes

```powershell
javac -encoding UTF-8 -Xlint:all -d build/classes *.java
java -cp build/classes TestesSistema
```

`TestesSistema` usa arquivos temporários independentes da base da aplicação. Cobre permissões dos perfis, privacidade, credenciais, duplicatas, tarifas, capacidade, disputa concorrente pela reserva, todas as combinações de estado/transição para proprietário, outro cliente e gerente, cancelamentos, relatório, persistência dos quatro tipos de veículo e de todos os status, caracteres especiais, bloqueio de instâncias, corrupção de arquivo, Dijkstra e importação da malha de mil cidades. O programa lança erro se uma verificação falhar.

## Cinco situações de risco e estudos de caso

As duas situações de volume abaixo analisam uma possível evolução multiusuário. **Hoje a aplicação é um terminal com uma sessão e uma ação por vez, e uma segunda instância da mesma pasta é bloqueada.** Não há servidor recebendo pedidos simultâneos de vários usuários. Mitigações propostas são identificadas para não confundi-las com funcionalidades implementadas.

| Situação | Problema | Impacto | Mitigação ligada às classes |
| --- | --- | --- | --- |
| 1. Duas solicitações tentam reservar a última moto disponível antes de qualquer pagamento | As duas podem ler disponibilidade antes de uma delas efetivar a reserva | Dois fretes prometidos para o mesmo veículo, com atraso de uma entrega | **Implementado:** `Veiculo.alocarParaFrete()` e `SistemaFretes.solicitarPedido()` sincronizam a reserva; a segunda tentativa recebe `RegraNegocioException`. `GerenciadorArquivos` bloqueia outra instância da base e valida exclusividade ao carregar |
| 2. Na futura versão multiusuário, muitos clientes e o gerente pedem relatórios ao mesmo tempo sobre um histórico de 100 mil pedidos | `SistemaFretes.gerarRelatorio()`, `RelatorioCliente` e `RelatorioGerente` precisam percorrer e copiar dados; pedidos repetidos multiplicam CPU e memória, mesmo sem haver uma alteração no histórico | Relatórios e outras operações ficam lentos; os solicitantes esperam e podem repetir o pedido, aumentando a carga | **Implementado:** cada relatório trabalha com valores imutáveis capturados na geração; a CLI atende sequencialmente. **Proposto para servidor:** cache por usuário/papel e versão dos dados, fila limitada de geração, prazo máximo de espera e invalidação do cache ao mudar pedidos/frota |
| 3. Um cliente tenta gerar o relatório global ou usar um ID de pedido de outro cliente | Filtrar somente o menu permitiria contornar a tela e consultar dados de outra pessoa | Exposição de valores de outros clientes e do faturamento da operação | **Implementado:** `SistemaFretes` usa a sessão autenticada; `RelatorioCliente` filtra pelo ID do solicitante; `RelatorioGerente` rejeita papel cliente. `PedidoFrete.transicionar()` e `SistemaFretes.alterarStatus()` também conferem propriedade e perfil |
| 4. A aplicação encerra ou falha durante a gravação logo após pagamento ou entrega | Estado do pedido e disponibilidade do veículo poderiam ser gravados em momentos diferentes | Pedido perdido, reserva duplicada ou frota incompatível com o histórico ao reiniciar | **Implementado:** `GerenciadorArquivos` grava snapshot único em temporário, sincroniza e faz substituição atômica; confere rodapé, referências e reservas na leitura. **Operacional:** manter backup externo para falha de disco, que a atomicidade não resolve |
| 5. Muitas cotações repetem buscas em uma malha de milhares de cidades e estradas | `PlanejadorRotas` chama `BuscadorDijkstra` a cada consulta; mapas e fila de prioridade são reconstruídos, consumindo CPU e memória | Cotação lenta e, na CLI, espera antes de aceitar o próximo comando; num servidor sem limites, excesso de buscas concorrentes | **Atual:** execução síncrona da CLI evita cálculos simultâneos nessa sessão. **Proposto:** cache por origem/destino e versão da `MalhaRodoviaria`, invalidado ao cadastrar cidade/estrada; fila limitada com poucos cálculos por vez, timeout e mensagem de lotação. Enfileirar limita concorrência, mas não acelera cada busca |

**Resposta sobre desempenho:** pode ficar pesado se crescerem o histórico, a malha ou o número de solicitações. Cada relatório faz passagens lineares pelos pedidos e, no gerencial, pela frota; Dijkstra com fila de prioridade tem custo da ordem de `O((V + E) log V)`, com `V` cidades e `E` estradas. Não há promessa de desempenho para 100 mil pedidos: esse número define um cenário de estudo, não uma carga já certificada.

**Fila síncrona:** a solicitação espera sua vez e aguarda o resultado. Isso controla quantos trabalhos rodam ao mesmo tempo, mas aumenta a espera quando a chegada de pedidos supera a capacidade. Uma fila ilimitada ou somente adicionar `synchronized` não resolve sobrecarga; uma evolução precisaria também de limite de espera, tamanho máximo, cache e medição da carga real. Essas filas e caches ainda não estão implementados.

## Regras e recursos não implementados

- Pagamento e cancelamento são simulações de estado. Não há integração bancária, transação financeira real, reembolso automático ou conciliação. Cancelados pagos deixam de compor o faturamento operacional.
- Não há prazo de expiração de reservas pendentes, entregas parciais, devolução após trânsito, reentrega ou sinistro.
- Não há validação dos dígitos verificadores de CPF/CNPJ ou do padrão legal da placa. O documento é obrigatório e sua unicidade é textual; formatos com pontuação diferente não são normalizados.
- Não há cubagem da carga, múltiplos pedidos simultâneos por veículo, roteirização com várias entregas, rastreamento por GPS, janelas de entrega, pedágios ou tributos reais.
- Não há alteração de capacidade/tipo do veículo, edição/exclusão de usuários ou cidades/estradas, cadastro de outros gerentes pelo menu, recuperação de senha ou gestão de sessões remotas.
- Filas de processamento, timeout, cache de relatórios/rotas e testes de carga de servidor multiusuário não estão implementados.
- A base é local e de uma instância por pasta. Não há banco distribuído, auditoria de eventos com data/hora, cópias de segurança automáticas ou criptografia dos dados cadastrais no disco.

## Arquitetura e UML

O [diagrama de classes completo](docs/DIAGRAMA_CLASSES.md) inclui classes, interface, enumeração, heranças, associações e multiplicidades. Pode ser visualizado por um renderizador Mermaid, como o preview do GitHub.

Para abrir a versão visual local com zoom e movimento, abra [docs/diagrama-classes.html](docs/diagrama-classes.html) no navegador. Também há uma [imagem SVG](docs/diagrama-classes.svg) e o [código Mermaid](docs/diagrama-classes.mmd) para edição.

- **Domínio:** `Usuario`, `PapelUsuario`, `PedidoFrete`, `StatusPedido`, `Veiculo` e subclasses, `Cidade`, `Estrada` e `Rota`.
- **Rotas:** `BuscadorRota` define a estratégia; `BuscadorDijkstra` a implementa; `PlanejadorRotas` delega a busca.
- **Controle:** `SistemaFretes` concentra cadastros, sessão, permissões, pedidos e relatório. `Main` lê o terminal e salva as mutações confirmadas.
- **Relatórios:** `Relatorio`, `RelatorioCliente` e `RelatorioGerente` definem escopos e cálculos polimórficos; `RelatorioOperacional` mantém o resumo numérico de compatibilidade.
- **Apresentação:** `Terminal` formata menu, cotações, pedidos, frota e relatório. `CotacaoFrete` (com suas opções) transporta resultados de cotação para a interface; as regras continuam em `SistemaFretes` e nas classes de domínio.
- **Persistência:** `LeitorArquivo` importa a malha inicial; `GerenciadorArquivos` grava e recupera todo o estado.
- **Validação:** `RegraNegocioException` representa recusas de negócio; `TestesSistema` exercita os fluxos completos.
