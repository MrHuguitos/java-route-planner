# 🗺️ Java Route Planner

Um programa eficiente desenvolvido em Java capaz de modelar malhas rodoviárias e planejar rotas entre cidades.

O programa carrega as conexões viárias a partir de um arquivo de texto formatado (`origem;destino;distancia`) e constrói um grafo bidirecional ponderado em memória. Utilizando algoritmos de busca em grafos (como Busca em Profundidade - *DFS* com *backtracking*), ele identifica caminhos válidos entre duas localidades informadas e calcula a distância total percorrida.

---

## ✨ Funcionalidades

* **Modelagem de Grafos Rodoviários:** Representação de cidades e estradas em um grafo não-direcionado e ponderado utilizando listas de adjacência (`Map<String, List<Estrada>>`).
* **Algoritmo de Busca de Rotas:** Implementação de busca em profundidade (*Depth-First Search* - DFS) com *backtracking* e controle de cidades visitadas para evitar loops.
* **Padrão de Projeto Strategy:** Interface `BuscadorRota` desacoplada do `PlanejadorRotas`, permitindo trocar ou plugar facilmente outros algoritmos de busca (como BFS, Dijkstra ou A*).
* **Interface CLI Interativa:** Execução via terminal com suporte a buscas consecutivas e validação de existência das cidades na base.
* **Gerenciamento Seguro de Recursos:** Carregamento de arquivos com *try-with-resources* (`BufferedReader`) e codificação explícita em `UTF-8`.

---

## 🛠️ Pré-requisitos

Para compilar e executar este projeto, você precisará de:
* **Java Development Kit (JDK)** versão 21 ou superior (recomendado JDK 25 LTS).

---

## 🚀 Como Compilar e Executar

### 1. Compilar

Abra o terminal na pasta raiz do projeto e execute:

```bash
javac *.java
```

Isso compilará todas as classes e gerará os respectivos arquivos `.class`.

### 2. Executar

Após compilar, execute a classe principal passando o arquivo da malha rodoviária:

```bash
java Main <arquivo_da_malha>
```

> **Dica:** A partir das versões recentes do Java, você também pode compilar e executar diretamente em uma única etapa:
> ```bash
> java Main.java <arquivo_da_malha>
> ```

---

## 💻 Como Usar

O programa exige um argumento obrigatório via linha de comando:

* `<arquivo_da_malha>`: caminho para o arquivo de texto contendo as estradas no formato `origem;destino;distancia`

### Exemplos de Uso

**Utilizando a malha do Rio Grande do Norte:**
```bash
java Main data/rn.txt
```

**Utilizando a malha de São Paulo:**
```bash
java Main data/sp.txt
```

**Utilizando uma malha com 1000 cidades:**
```bash
java Main data/malha_1000_cidades.txt
```

---

### 📋 Exemplo de Saída

```text
Malha rodoviária carregada com 12 cidades.

Cidade de origem: Natal
Cidade de destino: Caicó

Rota encontrada: 
Natal -> Santa Cruz -> Currais Novos -> Caicó
Distância total: 300 km

Deseja buscar outra rota? (s/n): n
Encerrando o routeplanner.
```

Caso não haja rota disponível entre as duas cidades:

```text
Não há rota disponível entre Natal e Cidade Inacessível.
```

Ou caso uma das cidades informadas não esteja cadastrada:

```text
Cidade de origem ou destino não encontrada.
```

---

## 🏗️ Estrutura do Projeto

* [Main.java](file:///c:/Users/Hugo%20Araujo/Documents/LP2/router/Main.java): Ponto de entrada da aplicação, validação de argumentos e loop de interação no terminal.
* [MalhaRodoviaria.java](file:///c:/Users/Hugo%20Araujo/Documents/LP2/router/MalhaRodoviaria.java): Representação do grafo da malha viária através de listas de adjacências bidirecionais.
* [Cidade.java](file:///c:/Users/Hugo%20Araujo/Documents/LP2/router/Cidade.java): Modela os vértices do grafo (cidades).
* [Estrada.java](file:///c:/Users/Hugo%20Araujo/Documents/LP2/router/Estrada.java): Modela as arestas ponderadas (origem, destino e distância em km).
* [Rota.java](file:///c:/Users/Hugo%20Araujo/Documents/LP2/router/Rota.java): Modela o resultado da busca (status, sequência de cidades e distância total).
* [BuscadorRota.java](file:///c:/Users/Hugo%20Araujo/Documents/LP2/router/BuscadorRota.java): Interface da estratégia (*Strategy*) para algoritmos de busca.
* [BuscadorDFS.java](file:///c:/Users/Hugo%20Araujo/Documents/LP2/router/BuscadorDFS.java): Implementação de busca em profundidade com *backtracking*.
* [PlanejadorRotas.java](file:///c:/Users/Hugo%20Araujo/Documents/LP2/router/PlanejadorRotas.java): Contexto que delega o cálculo de rota para o buscador configurado.
* [LeitorArquivo.java](file:///c:/Users/Hugo%20Araujo/Documents/LP2/router/LeitorArquivo.java): Parser e carregador de conexões a partir de arquivos formatados em UTF-8.
* **data/**: Diretório com os arquivos de teste de malhas rodoviárias (`rn.txt`, `sp.txt`, `malha_1000_cidades.txt`).

---

## 👨‍💻 Autor

Desenvolvido por **Hugo Araujo** (2026).

GitHub: https://github.com/MrHuguitos

