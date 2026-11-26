# Atividade de Caixa Branca — Cenário 1: autenticação JDBC

## 1. Introdução

Este projeto analisa a classe `AutenticacaoLegada` mostrada na imagem fornecida para o cenário 1 (autenticação com JDBC). A cópia em `original/` representa o código-base transcrito; `revisado/` contém uma proposta de correção. A transcrição foi baseada na imagem, já que não foi fornecido arquivo `.java` original. A senha `123` do código ilustrativo foi preservada somente na cópia didática do legado; ela não é uma credencial real e não deve ser reutilizada.

## 2. Execução

Requer JDK 17 ou superior. Os testes usam um repositório falso e não precisam de MySQL nem de bibliotecas externas.

No PowerShell, a partir da raiz:

```powershell
New-Item -ItemType Directory -Force build | Out-Null
javac -d build original/AutenticacaoLegada.java revisado/*.java testes/TestesAutenticacao.java testes/TestesLegado.java
java -cp build testes.TestesAutenticacao
java -cp build TestesLegado
```

A saída das duas execuções foi registrada em `evidencias/resultado-testes.txt`. `TestesLegado` verifica a falha esperada no ambiente sem driver MySQL e observa o `false` retornado após a exceção oculta. A classe `RepositorioUsuariosJdbc` compila, mas não foi conectada a um servidor: para usá-la, inclua o driver MySQL no classpath e configure `url`, `usuarioBanco` e `senhaBanco` fora do código (por exemplo, por variáveis de ambiente na aplicação que constrói o repositório).

## 3. Análise estática

A planilha `PLANO_DE_TESTE.xlsx`, aba `CAIXA BRANCA (ESTÁTICO)`, contém as ocorrências, categorias, severidades justificadas, riscos e recomendações. Como nenhum modelo da disciplina estava presente na pasta de trabalho, foi criado um arquivo novo com a aba pedida; adapte as colunas ao modelo oficial se ele for disponibilizado.

Principais achados: a senha do banco está no código; a consulta concatena credenciais e permite injeção SQL; os `catch` vazios escondem falhas; conexão, `Statement` e `ResultSet` não são fechados; os atributos mantêm estado entre chamadas e podem retornar autenticação antiga; entradas não são validadas; falta documentação útil; `autenticar` mistura conexão, consulta, decisão e estado de sessão. A recomendação correspondente a cada achado está detalhada na planilha.

## 4. Grafos de fluxo de controle

As imagens abaixo e seus fontes editáveis estão em `diagramas/`. Convenções: entrada e saída são nós próprios; comandos sequenciais são nós; o trabalho feito dentro da chamada JDBC está agregado em um nó operacional; cada `try` tem um caminho normal e um caminho excepcional ao `catch`; exceções modeladas são as que podem escapar da chamada de conexão/consulta (incluindo indisponibilidade e erro JDBC). Não foram desenhadas exceções individuais de cada linha, pois todas convergem para o mesmo `catch`. Em `autenticar`, o nó da operação JDBC agrega `createStatement`, `executeQuery` e a leitura do resultado; falha em qualquer uma dessas operações segue para o catch. O caminho em que `abrirConexao` retorna `null` também chega à chamada e pode lançar exceção, capturada pelo `catch` de `autenticar`.

### `abrirConexao()`

![Grafo de abrirConexao](diagramas/abrirConexao.svg)

| Métrica | Valor |
|---|---:|
| N (nós) | 7 |
| E (arestas) | 7 |
| P (componentes) | 1 |
| V(G) = E − N + 2P | 2 |
| Conferência | 1 decisão excepcional binária (normal/catch) + 1 = 2 regiões |

Caminhos básicos independentes: (1) `1-2-3-4-6-7`, conexão obtida; (2) `1-2-3-4-5-6-7`, falha na conexão e retorno de `null`. São linearmente independentes porque o segundo acrescenta a aresta para o catch.

### `autenticar(usuario, senha)`

![Grafo de autenticar](diagramas/autenticar.svg)

| Métrica | Valor |
|---|---:|
| N (nós) | 9 |
| E (arestas) | 10 |
| P (componentes) | 1 |
| V(G) = E − N + 2P | 3 |
| Conferência | 2 decisões binárias (resultado encontrado? e exceção?); 2 + 1 = 3 regiões |

Caminhos básicos independentes: (1) `1-2-3-4-5-6-8-9`, consulta retorna linha; (2) `1-2-3-4-5-8-9`, consulta sem linha; (3) `1-2-3-4-7-8-9`, falha capturada, incluindo conexão `null`. O fluxo de exceção é uma decisão binária adicional à decisão explícita `if`; por isso a checagem por decisões conta ambas. Não há laços nem `switch` nesses métodos.

## 5. Matriz de testes e resultados

Os testes executados cobrem o serviço revisado com um repositório falso. Pré-condição comum: código compilado com JDK 17+; o fake contém somente `ana / segredo → Ana`. Resultado observado para os sete casos: passaram. A evidência reproduzível é o comando da seção 2 e a saída salva em `evidencias/resultado-testes.txt`.

| ID | Método/versão | Caminho/condição | Entrada | Pré-condição | Esperado | Observado | Evidência |
|---|---|---|---|---|---|---|---|
| T01 | `Autenticador` revisado | credenciais correspondem | `ana`, `segredo` | fake configurado | retorna Ana | Passou | saída `valid credentials` |
| T02 | `Autenticador` revisado | usuário existe, senha diverge | `ana`, `errada` | fake configurado | vazio | Passou | saída `wrong password` |
| T03 | `Autenticador` revisado | usuário não encontrado | `inexistente`, `x` | fake configurado | vazio | Passou | saída `unknown user` |
| T04 | `Autenticador` revisado | validação de entrada | `null`, `x` | nenhuma | vazio sem consulta | Passou | saída `null input` |
| T05 | `Autenticador` revisado | validação de borda | espaços, `x` | nenhuma | vazio sem consulta | Passou | saída `blank input` |
| T06 | `Autenticador` revisado | texto com padrão de injeção | `' OR '1'='1`, `x` | fake compara igualdade | vazio | Passou | saída `injection string treated as data` |
| T07 | `Autenticador` revisado | exceção do repositório | `ana`, `segredo` | fake lança erro | erro propagado, não sucesso falso | Passou | log, último caso da suíte revisada |
| T08 | `abrirConexao` legado | ramo excepcional do grafo | URL JDBC da classe | driver MySQL ausente no ambiente | exceção escondida e `null` retornado | Passou | log, demonstração do legado |
| T09 | `autenticar` legado | operação após conexão `null` | `ana`, `qualquer` | driver MySQL ausente | exceção escondida e `false` observado | Passou | log, demonstração do legado |

Os testes automatizados validam o serviço e o contrato do repositório falso, não o driver, o SQL no MySQL nem o fechamento real de recursos. O caminho excepcional JDBC exige um banco/driver indisponível ou um test double de conexão; isso não foi executado. Para uma etapa futura, pode-se injetar uma fábrica de conexão e usar doubles JDBC para provocar falha em cada operação e observar o fechamento. O grafo original é análise estática; a versão legado não foi executada contra um banco real por conter credencial fixa, consulta vulnerável e recursos não fechados.

## 6. Correções e comparação

| Aspecto | Original | Revisado |
|---|---|---|
| SQL | concatena entrada em `Statement` | parâmetros em `PreparedStatement` |
| segredo do banco | embutido na URL | recebido por configuração externa |
| recursos | sem fechamento explícito | `try-with-resources` para conexão, comando e resultado |
| erros | exceções ignoradas | falhas JDBC convertidas em exceção contextual, preservando causa |
| estado | booleano e usuário mutáveis compartilhados | resultado imutável por chamada |
| entradas | aceita `null`/vazio | valida ausência e espaços em branco |
| responsabilidades | autenticação, SQL e sessão na mesma classe | serviço separado do repositório JDBC por interface |
| V(G) legado | abrirConexao 2; autenticar 3 | estrutura mudou; não se reivindica equivalência estrutural. No serviço `Autenticador.autenticar`, contando cada condição booleana do `||` como decisão de curto-circuito, há quatro decisões e V(G)=5. O repositório JDBC tem fluxo próprio e não é um dos métodos de referência do exercício. |

Observação sobre senha de usuário: a consulta original compara senha em texto puro. Em um sistema real, senhas de usuários devem ser armazenadas como hashes resistentes com salt e comparadas por uma biblioteca adequada; trocar apenas para `PreparedStatement` não corrige armazenamento inseguro. Este exercício não inclui esquema nem política de migração, então isso fica registrado como limitação e recomendação de produção.

## 7. Limitações

O original foi transcrito visualmente e pode não refletir detalhes invisíveis da captura. Não há template da planilha, servidor MySQL, driver JDBC ou esquema de banco fornecido. Assim, a execução comprova os caminhos do serviço revisado por fake; o acesso JDBC real e os fluxos excepcionais do driver permanecem não verificados. O desenho simplifica várias exceções possíveis em uma aresta para cada `catch`.

## 8. Conclusão

A análise identificou riscos críticos de injeção SQL e credencial fixa, além de falhas de confiabilidade por exceções silenciosas, recursos não fechados e estado antigo. A proposta revisada corrige esses pontos no código demonstrável e os testes reproduzíveis confirmam os comportamentos do serviço. Antes de uso real, ainda são necessários driver e banco de teste, gerenciamento de segredo, armazenamento de senha com hash e testes de integração.
