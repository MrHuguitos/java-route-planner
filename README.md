# Java Route Planner — Gestão de fretes

Projeto acadêmico em Java para um fluxo de entregas de e-commerce: cotação pela menor rota, reserva de veículo, pagamento simulado, despacho, entrega e cancelamento. Interface de terminal, dois perfis de acesso e persistência em arquivo de texto, sem bibliotecas externas.

Consulte o [resumo do sistema em PDF](output/pdf/resumo-sistema-route-planner.pdf), com o funcionamento, as funcionalidades e a tabela de permissões de cliente e gerente. Esse arquivo é atualizado no mesmo caminho, sem versões antigas duplicadas.

## Identificação do grupo

| Integrante | Matrícula |
| --- | --- |
| [Hugo Araujo](https://github.com/MrHuguitos) | 20250027565 |
| [Lucas Gabriel Mendes da Silva](https://github.com/GabrielMendessDev) | 20250032082 |

Instituição, disciplina, turma e docente: **a preencher pelo grupo antes da entrega no SIGAA**. Os dados não disponíveis no repositório não foram inventados.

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
| 15 | Relatório operacional | Gerente; faturamento, veículos em rota/alocados e quantidades por status |

As operações **9 a 15** são as sete funcionalidades de negócio além dos cadastros e consultas básicos. A autorização é verificada por `SistemaFretes`, independentemente do texto exibido no menu; `PedidoFrete` também valida o ator em cada transição.

## Regras de negócio implementadas

- `Usuario` é abstrata; `Cliente` e `GerenteLogistica` têm atributos próprios e implementam permissões distintas. Login único, sem distinção entre maiúsculas/minúsculas; CPF/CNPJ textual único entre clientes.
- Senhas são armazenadas como hash PBKDF2-HMAC-SHA256 (120.000 iterações, salt aleatório de 16 bytes e chave de 256 bits). Base64 no arquivo serve apenas para codificar campos, não para proteger dados cadastrais.
- Cada pedido tem ID UUID, um cliente, uma rota imutável, um veículo, peso positivo e finito e valor em `BigDecimal`, com duas casas nas cotações.
- O veículo é reservado **na criação**, ainda em `AGUARDANDO_PAGAMENTO`, e permanece ocupado até a entrega ou cancelamento. Uma segunda reserva falha. A alocação é sincronizada no objeto `Veiculo`.
- Pagar novamente, repetir despacho/entrega, pular etapas, reabrir pedido terminal e cancelar em trânsito ou depois da entrega são operações recusadas.
- Peso e capacidade não aceitam `NaN`, infinito, zero ou negativos. Excesso de peso e limites específicos dos veículos impedem a contratação.
- Estradas são bidirecionais, com distância positiva. O cadastro interativo rejeita duplicatas entre o mesmo par de cidades. Cidades usam o nome exato, incluindo acentos e maiúsculas/minúsculas.
- Dijkstra devolve uma rota inexistente para cidades ausentes ou desconectadas. A soma de distâncias é protegida contra estouro de `int`; rotas com distância a partir de `Integer.MAX_VALUE` km não são representadas. Origem igual ao destino gera rota de zero km, ainda sujeita à taxa do veículo.
- Atualização de veículo modifica apenas o modelo, quando livre. Placa, capacidade e atributos tarifários permanecem estáveis. O histórico mantém referências ao cadastro; o nome do modelo exibido acompanha sua atualização.
- Veículo citado em qualquer pedido, inclusive terminal, não pode ser excluído. Exclusão de cidades/estradas não é oferecida, preservando as referências do histórico.
- O relatório soma valores de `PAGO`, `EM_TRANSITO` e `ENTREGUE`. Exclui pendentes e cancelados. “Em rota” conta `EM_TRANSITO`; “reservados/alocados” inclui também reservas e pedidos pagos.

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

O caminho do pedido usa nomes também codificados em Base64, separados por vírgulas, dentro do último campo. Rota e valor são recuperados do histórico, sem recalcular a menor rota ou substituir o preço pela tarifa atual.

Na leitura, os objetos são reconstruídos na ordem malha → usuários → frota → pedidos. Pedidos ativos refazem a reserva; a disponibilidade reconstruída deve coincidir com a gravada. São validados tipos, campos, referências, identificadores, status, trechos/distância das rotas e exclusividade da reserva. Arquivo inválido interrompe a inicialização e não é substituído por uma base vazia.

Na escrita, o snapshot completo é gravado em arquivo temporário na mesma pasta, sincronizado e movido atomicamente sobre `sistema.txt`. Se o sistema de arquivos não oferecer movimentação atômica, a gravação falha. A sessão mantém um bloqueio em `sistema.lock`, impedindo duas instâncias de modificar a mesma base. O arquivo de lock pode continuar no disco após o encerramento; o bloqueio efetivo é liberado pelo sistema operacional.

Uma falha de gravação encerra o programa antes de aceitar outras operações. A última alteração em memória pode não ter sido persistida; a aplicação não anuncia sucesso antes da gravação. Mantenha cópias de segurança do snapshot para recuperação de exclusão manual ou falha de disco. Arquivos de dados e de compilação são ignorados pelo Git.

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

## Cinco situações de risco

| Situação | Problema | Impacto | Mitigação ligada às classes |
| --- | --- | --- | --- |
| Dois pedidos tentam reservar o mesmo veículo | Ambas as solicitações podem observar disponibilidade antes de alocar | Venda de dois fretes sem capacidade de atendimento | `Veiculo.alocarParaFrete()` e `SistemaFretes.solicitarPedido()` são sincronizados; `GerenciadorArquivos` bloqueia uma segunda instância da mesma base e valida uma única reserva ativa por placa |
| Gerente tenta remover veículo ou cidade que participa de um pedido | As referências do histórico podem deixar de existir | Pedido impossível de consultar, despachar ou recuperar do arquivo | `SistemaFretes.removerVeiculo()` rejeita veículo alocado ou com histórico; não há remoção de `Cidade`/`Estrada`; `GerenciadorArquivos` verifica referências e trechos |
| Cliente informa ID de pedido de outra pessoa ou tenta despachar sua própria carga | Autorização apenas na interface permitiria acesso indevido | Exposição de dados e alteração operacional indevida | `SistemaFretes.consultarPedidos()` filtra por proprietário; `alterarStatus()` e `PedidoFrete.transicionar()` validam identidade, perfil e transição |
| Programa encerra durante gravação ou o snapshot é truncado | Dados de usuários, frota e pedidos podem divergir | Perda do histórico ou veículo ocupado sem pedido correspondente | `GerenciadorArquivos` usa snapshot único, arquivo temporário, `force`, substituição atômica, rodapé e validação de integridade; falha encerra a operação; cópia de segurança externa mitiga falha física |
| Chegam peso inválido, estrada negativa ou comando para pular estados | Dijkstra, cálculo tarifário ou liberação de veículo podem produzir dados inválidos | Frete incorreto, entrega sem pagamento ou dupla utilização de veículo | `Veiculo` valida números finitos/capacidade; `Estrada` exige distância positiva; `BuscadorDijkstra` evita estouro; `PedidoFrete` recusa etapas ilegais e estados terminais não reabrem |

## Regras e recursos não implementados

- Pagamento e cancelamento são simulações de estado. Não há integração bancária, transação financeira real, reembolso automático ou conciliação. Cancelados pagos deixam de compor o faturamento operacional.
- Não há prazo de expiração de reservas pendentes, entregas parciais, devolução após trânsito, reentrega ou sinistro.
- Não há validação dos dígitos verificadores de CPF/CNPJ ou do padrão legal da placa. O documento é obrigatório e sua unicidade é textual; formatos com pontuação diferente não são normalizados.
- Não há cubagem da carga, múltiplos pedidos simultâneos por veículo, roteirização com várias entregas, rastreamento por GPS, janelas de entrega, pedágios ou tributos reais.
- Não há alteração de capacidade/tipo do veículo, edição/exclusão de usuários ou cidades/estradas, cadastro de outros gerentes pelo menu, recuperação de senha ou gestão de sessões remotas.
- A base é local e de uma instância por pasta. Não há banco distribuído, auditoria de eventos com data/hora, cópias de segurança automáticas ou criptografia dos dados cadastrais no disco.

## Arquitetura e UML

O [diagrama de classes completo](docs/DIAGRAMA_CLASSES.md) inclui classes, interface, enumeração, heranças, associações e multiplicidades. Pode ser visualizado por um renderizador Mermaid, como o preview do GitHub.

Para abrir a versão visual local com zoom e movimento, abra [docs/diagrama-classes.html](docs/diagrama-classes.html) no navegador. Também há uma [imagem SVG](docs/diagrama-classes.svg) e o [código Mermaid](docs/diagrama-classes.mmd) para edição.

- **Domínio:** `Usuario`, `Cliente`, `GerenteLogistica`, `PedidoFrete`, `StatusPedido`, `Veiculo` e subclasses, `Cidade`, `Estrada` e `Rota`.
- **Rotas:** `BuscadorRota` define a estratégia; `BuscadorDijkstra` a implementa; `PlanejadorRotas` delega a busca.
- **Controle:** `SistemaFretes` concentra cadastros, sessão, permissões, pedidos e relatório. `Main` lê o terminal e salva as mutações confirmadas.
- **Apresentação:** `Terminal` formata menu, cotações, pedidos, frota e relatório. `CotacaoFrete` (com suas opções) e `RelatorioOperacional` transportam resultados numéricos para a interface; as regras continuam em `SistemaFretes` e nas classes de domínio.
- **Persistência:** `LeitorArquivo` importa a malha inicial; `GerenciadorArquivos` grava e recupera todo o estado.
- **Validação:** `RegraNegocioException` representa recusas de negócio; `TestesSistema` exercita os fluxos completos.
