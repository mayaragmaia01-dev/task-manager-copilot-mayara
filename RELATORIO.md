# Relatório da atividade

## Integrantes
- Mayara Gabriele Cardoso Maia — 22606499

Branch: `aluno/task-priority-filters`

## Prompts utilizados

Os prompts de contexto, exploração do backend e code review foram executados no Copilot Chat do VS Code.
O resumo de cada resposta está logo abaixo do prompt correspondente.

Contexto (passo 3), sem alterar arquivos:
```text
Leia AGENTS.md e .github/copilot-instructions.md. Não altere arquivos.
Explique a arquitetura do projeto, as regras de domínio e quando cada Skill deve ser usada.
```
**Resposta do Copilot (resumo):** explicou a arquitetura Controller → Service → Repository → H2,
com DTOs (`TaskRequest`/`TaskResponse`), injeção por construtor e o `GlobalExceptionHandler`
devolvendo erros em JSON sem stack trace. Listou o contrato de `/api/tasks`, as regras de domínio
e quando usar cada Skill: `backend-java` para API e domínio, `frontend` para a tela, `testing` para
testes e `code-review` para revisar sem editar. Nenhum arquivo foi alterado.
A resposta já trazia a prioridade obrigatória e os filtros `title`/`status`, que acrescentamos ao
`AGENTS.md`: sinal de que o Copilot usa esse arquivo como contexto.

Exploração do backend (passo 4):
```text
Use as regras de AGENTS.md e a Skill backend-java.
Não altere arquivos. Explique o fluxo completo de POST /api/tasks,
do JSON recebido até a gravação no H2, citando as classes envolvidas.
```
**Resposta do Copilot (resumo):** o JSON chega ao `TaskController`, o Jackson converte para
`TaskRequest` e o Bean Validation (`@Valid`) confere as regras. Em seguida o `TaskService.create()`
cria a `Task` e chama `TaskRepository.save()`, e o Hibernate faz o `INSERT` no H2, que gera o ID.
A tarefa salva vira `TaskResponse` e volta com HTTP 201 e o cabeçalho `Location`.
Conferimos no código: se a validação falhar, a API responde 400 e o Service nem é chamado.
Exemplo de corpo válido dado pelo Copilot:
`{"title":"Estudar Spring","description":"Revisar JPA","status":"PENDING","priority":"HIGH"}` → 201 Created.

Prioridade — análise e plano (passo 7):
```text
Leia AGENTS.md e use backend-java, frontend e testing quando aplicável.
Novo requisito: toda tarefa deve possuir prioridade LOW, MEDIUM ou HIGH.
Não implemente ainda. Analise impactos em entidade, DTOs, serviço, API,
frontend, validação e testes. Apresente um plano incremental e os arquivos afetados.
```
```text
Implemente o plano em pequenas etapas. Preserve a arquitetura.
Ao final de cada etapa, compile ou execute os testes relevantes.
Não adicione frameworks nem dependências desnecessárias.
```

Testes (passo 8):
```text
Use a Skill testing. Revise TaskServiceTest e crie testes para a prioridade.
Use Arrange, Act, Assert. Não enfraqueça asserções existentes.
Execute mvn test e explique eventuais falhas.
```

Depuração (passo 9):
```text
A listagem deixou de funcionar. Não altere nada ainda.
Investigue frontend e backend, identifique causa raiz, apresente evidência
e proponha a menor correção. Aguarde minha autorização para editar.
```

Code review (passo 10). Como as mudanças já estavam em commits, o diff analisado foi o da branch contra a `main`:
```text
Use a Skill code-review. Analise o diff entre main e aluno/task-priority-filters
(git diff main...aluno/task-priority-filters) e não edite arquivos.
Classifique achados em CRITICAL, HIGH, MEDIUM, LOW ou SUGGESTION.
Para cada achado, mostre arquivo, evidência, impacto e correção recomendada.
```
**Resposta do Copilot:** ver "Revisão feita pelo Copilot" na seção "Resultado do code review".

Desafio final — busca e filtro:
```text
Leia AGENTS.md e use backend-java, frontend e testing.
Novo requisito: GET /api/tasks deve aceitar ?title= (trecho do título, sem diferenciar
maiúsculas/minúsculas) e ?status=, separados ou combinados. Os filtros devem aparecer
no frontend. Nenhum Controller pode acessar Repository diretamente.
Não implemente ainda: apresente análise, plano incremental e arquivos afetados.
```
```text
Implemente o plano em etapas: repository, service, controller, tratamento de erro,
frontend e testes (service com Mockito, controller com MockMvc, repository com H2).
Execute mvn test ao final de cada etapa.
```

## Plano proposto pelo Copilot

**Prioridade**
1. Criar `enum TaskPriority { LOW, MEDIUM, HIGH }` no pacote `entity`.
2. `Task`: novo campo `priority` (`@Enumerated(STRING)`, `nullable = false`) no construtor e em `update`.
3. DTOs: `TaskRequest.priority` com `@NotNull`; `TaskResponse.priority`.
4. `TaskService`: repassar a prioridade em `create`, `update` e `toResponse`.
5. `GlobalExceptionHandler`: devolver 400 no formato `ApiError` quando o JSON tiver valor fora do enum (hoje cairia no erro padrão do Spring, com outro formato).
6. Frontend: `<select>` de prioridade (padrão Média), badge colorido na lista, preencher no "Editar".
7. Testes: atualizar os existentes para o novo construtor, sem tirar asserções, e criar testes de prioridade e de validação HTTP.

**Busca e filtro**
1. `TaskRepository`: consultas derivadas `findByTitleContainingIgnoreCase`, `findByStatus` e `findByTitleContainingIgnoreCaseAndStatus`.
2. `TaskService.findAll(title, status)`: aparar o título, tratar vazio como "sem filtro" e escolher a consulta certa. A regra fica no Service.
3. `TaskController`: `@RequestParam(required = false)` para `title` e `status`, apenas repassando ao Service.
4. `GlobalExceptionHandler`: 400 em `ApiError` para `?status=VALOR_INVALIDO`.
5. Frontend: campo de busca, select de status ("Todos"), botões Filtrar/Limpar e mensagem de lista vazia.
6. Testes nas três camadas.
7. Atualizar `AGENTS.md` (regra de domínio e contrato) e o exemplo `curl` do README.

## Alterações aceitas e rejeitadas

| Decisão | Situação | Motivo |
|---|---|---|
| `priority` obrigatória (`@NotNull`), igual a `status` | Aceita | O requisito diz que toda tarefa *deve* ter prioridade; fica consistente com `status`. |
| Valor padrão `MEDIUM` quando o cliente não envia prioridade | Rejeitada | Esconderia erro do cliente. O padrão Média ficou só no formulário do frontend. |
| Filtro com 3 consultas derivadas do Spring Data | Aceita | Simples, legível e sem dependências novas. O Spring Data escapa `%` e `_` no `Containing`. |
| Uma `@Query` JPQL com parâmetros nulos (`:title is null or ...`) | Rejeitada | Mais difícil de ler e testar, e parâmetros nulos em `lower()` têm comportamento frágil no Hibernate 6. |
| `JpaSpecificationExecutor` / Criteria API | Rejeitada | Exagero para dois filtros. |
| Handlers de 400 para JSON inválido e parâmetro inválido | Aceita | Cumpre o Definition of Done ("erros retornam JSON e status adequado") com o mesmo formato `ApiError`. |
| Formatar `app.js`, `index.html` e `styles.css` em commit separado | Aceita | O código era de uma linha só; separar a formatação deixa o diff das features revisável. |
| Busca enquanto digita (espera 300 ms) e filtro de status ao trocar o select | Aceita | Melhor uso; mantém também o botão Filtrar / Enter. |
| Contador de requisições em `load()` | Aceita | Corrige itens duplicados (ver code review). |
| Filtro por prioridade, ordenação, paginação | Rejeitada (fora do escopo) | Não pedidos nos critérios de aceite. |
| Novas dependências | Nenhuma adicionada | `spring-boot-starter-test` já traz JUnit 5, Mockito, MockMvc e AssertJ. |

## Evidências de testes

32 testes automatizados (JUnit 5 + Mockito + MockMvc + H2), todos no formato Arrange/Act/Assert:

| Classe | Tipo | O que cobre |
|---|---|---|
| `TaskServiceTest` (16) | Unitário (Mockito) | 4 testes originais preservados; item inexistente em update/delete; prioridade em create, update e findById; filtros: sem filtro, só título, título com espaços, só status, título + status, título em branco. |
| `TaskControllerTest` (11) | `@WebMvcTest` + MockMvc | 201 + `Location` + prioridade; 400 sem prioridade, prioridade inválida, título curto, update sem prioridade; 404 em JSON; `?title=&status=` juntos e separados; sem filtros; `?status=FINISHED` → 400. |
| `TaskRepositoryTest` (5) | `@DataJpaTest` (H2) | Busca ignora maiúsculas/minúsculas, trecho parcial, status, título + status e resultado vazio — prova o comportamento real do banco. |

**Resultado do `mvn test`** (Windows 11, Java 21, Maven 3.9.11): **32 testes, 0 falhas, 0 erros**.
O resultado foi confirmado de novo pelo Copilot, que rodou `mvn test` durante o code review.

### Aplicação rodando (`mvn spring-boot:run`)

**1. Lista com prioridade e status.** Cada tarefa mostra o status e a prioridade, com cor por prioridade.

![Lista de tarefas com prioridades](docs/prints/01-lista-com-prioridades.png)

**2. Busca por título ignorando maiúsculas/minúsculas.** Digitando `copi`, aparecem "Estudar Copilot" e "Revisar COPILOT".

![Busca por "copi"](docs/prints/02-busca-copi-ignora-maiusculas.png)

**3. Busca sem resultado.** Mostra a mensagem de lista vazia em vez de uma tela em branco.

![Busca sem resultado](docs/prints/03-busca-sem-resultado.png)

**4. API com os dois filtros** (critério de aceite). `GET /api/tasks?title=copilot&status=PENDING` devolve só "Revisar COPILOT", que está pendente.

![API filtrando por título e status](docs/prints/04-api-filtro-titulo-e-status.png)

**5. API com status inválido.** `GET /api/tasks?status=FINISHED` responde 400 em JSON, informando os valores aceitos e sem stack trace.

![API retornando 400](docs/prints/05-api-status-invalido-400.png)

**6. Aplicação encerrada sem erro.** Ao desligar com Ctrl+C, o `mvn spring-boot:run` terminou com BUILD SUCCESS. Este print é da execução da aplicação, não dos testes.

![Aplicação encerrada](docs/prints/06-aplicacao-encerrada.png)

Verificações extras feitas durante o desenvolvimento:
- Teste de navegador (20 verificações): criar com prioridade, editar a prioridade, busca `copilot` encontrando "Estudar Copilot" e "Revisar instruções do COPILOT", título + status, só status, busca ao digitar, Limpar, lista vazia, erro 400 exibido, excluir com confirmação, layout no celular e nenhum erro de JavaScript.
- Requisição enviada pelo frontend: `GET /api/tasks?title=copilot&status=PENDING` (critério de aceite).

Comandos curl para testar a API (passo 6). Os mesmos casos de filtro e de erro 400 aparecem nos prints 4 e 5:
```bash
curl -i -X POST http://localhost:8080/api/tasks -H "Content-Type: application/json" \
  -d '{"title":"Estudar Copilot","description":"Concluir o laboratório","status":"PENDING","priority":"HIGH"}'   # 201
curl -i "http://localhost:8080/api/tasks?title=copilot&status=PENDING"                                           # 200
curl -i "http://localhost:8080/api/tasks?title=COPILOT"                                                          # 200, ignora maiúsculas
curl -i "http://localhost:8080/api/tasks?status=DONE"                                                            # 200
curl -i "http://localhost:8080/api/tasks?status=FINISHED"                                                        # 400
curl -i -X POST http://localhost:8080/api/tasks -H "Content-Type: application/json" \
  -d '{"title":"ab","status":"PENDING","priority":"LOW"}'                                                         # 400 (título)
curl -i -X POST http://localhost:8080/api/tasks -H "Content-Type: application/json" \
  -d '{"title":"Estudar","status":"PENDING","priority":"URGENT"}'                                                 # 400 (prioridade)
```

## Erro investigado e causa raiz

**Erro introduzido:** em `app.js`, a linha `const api = '/api/tasks';` foi alterada de propósito para `const api = '/api/';`, apagando o trecho `tasks`.

**Sintoma:** depois de reiniciar a aplicação e recarregar a página, a lista ficou vazia e apareceu a mensagem vermelha "Falha na operação".

**Evidências:**
- Aba **Rede** do navegador (F12): `GET /api/` respondeu **404**. A coluna "Iniciador" mostra `app.js:36 (fetch)`, ou seja, a chamada errada partiu do JavaScript da página. O HTML, o CSS e o JS carregaram normalmente.
- Com o erro ainda no código, abrimos `http://localhost:8080/api/tasks` direto no navegador e veio `[]` (lista vazia, sem erro). O backend estava funcionando.
- No código, o `TaskController` está mapeado em `@RequestMapping("/api/tasks")`. Nenhum controller atende `/api/`, por isso o 404.
- A resposta 404 é o JSON padrão do Spring, que não tem o campo `message`. Por isso o `request()` do `app.js` mostra o texto genérico "Falha na operação".

![Aba Rede mostrando GET /api/ com 404](docs/prints/08-depuracao-404.png)

**Investigação com o Copilot:** mandamos o prompt de depuração (seção "Prompts utilizados"), pedindo para não alterar nada antes da autorização. O Copilot apontou como causa raiz o endpoint incorreto no frontend (`app.js: const api = '/api/';`), mostrou que o backend declara `@RequestMapping("/api/tasks")` e deu como evidência `GET /api/ → 404`. Esperou a autorização para editar. Respondemos "Pode aplicar a correção.", revisamos a mudança e clicamos em **Keep**.

**Causa raiz:** a URL base do frontend (`api` em `app.js`) não batia com o contrato da API definido no `AGENTS.md` e no `TaskController`.

**Menor correção:** restaurar `const api = '/api/tasks';` (1 linha).

**Confirmação:**
- Reiniciamos a aplicação e a listagem voltou a funcionar.
- `git diff src/main/resources/static/app.js` não mostrou nenhuma diferença, então o erro proposital não entrou em nenhum commit.

**Imprevisto:** na primeira tentativa de reiniciar apareceu `Port 8080 was already in use`, porque a instância anterior ainda estava rodando em outro terminal. Encerramos esse processo e rodamos `mvn spring-boot:run` de novo.

**Lição:** a mensagem genérica escondeu o status 404, e a aba Rede foi a pista principal. Uma melhoria possível é mostrar o status HTTP quando a API não manda `message`.

## Resultado do code review

Revisão do `git diff main...aluno/task-priority-filters` com a Skill code-review:

| Severidade | Arquivo | Evidência | Impacto | Ação |
|---|---|---|---|---|
| MEDIUM | `app.js` (`load`) | Código original: `list.innerHTML=''` antes do `await` e `render` depois. Com várias chamadas simultâneas (Atualizar clicado várias vezes, ou a busca ao digitar), cada resposta acrescenta itens. Reproduzido com latência de 300 ms: **9 itens na tela para 3 tarefas**. | Lista duplicada ou de um filtro antigo. | **Corrigido**: contador `loadSeq` descarta respostas antigas e limpa a lista só na hora de desenhar. Mesmo cenário agora: 3 itens. |
| MEDIUM | `TaskRequest.java` | `@NotNull TaskPriority priority` | Mudança incompatível: clientes que não mandam `priority` (como o `curl` do README) recebem 400. | **Corrigido**: README e `AGENTS.md` atualizados. Decisão de não usar padrão registrada acima. |
| LOW | `Task.java` | Coluna `priority` `nullable = false` | Hoje é seguro (`ddl-auto=create-drop`, H2 em memória). Num banco persistente com `update`, linhas antigas quebrariam a criação da coluna. | Documentado. Se o banco for persistente, usar migração com `DEFAULT 'MEDIUM'`. |
| LOW | `TaskService.findAll` | Consultas sem `ORDER BY` | A ordem depende do banco (no H2 sai por id). | Sugestão futura: `Sort.by("id")`. |
| LOW | `TaskController` | `?status=pending` (minúsculo) → 400 | O cliente precisa mandar o enum em maiúsculas. | Aceito: a mensagem 400 lista os valores válidos, e o frontend usa os valores certos. |
| SUGGESTION | `GlobalExceptionHandler` | Sem handler genérico para `Exception` | Erros 500 seguem o padrão do Spring (JSON, sem stack trace, por causa de `include-stacktrace=never`), mas em outro formato. | Pode virar um handler 500 com `ApiError` e mensagem genérica. |
| SUGGESTION | `upper(title) like` | Busca sem índice | Varredura completa da tabela. Irrelevante neste tamanho de dados. | Nenhuma ação. |

Checklist do `AGENTS.md`:
- Controller → Service → Repository preservado (`grep repository controller/` sem resultados).
- DTOs na entrada e na saída; injeção por construtor.
- Validação no DTO e erros em JSON (400/404).
- Sem segredos e sem stack trace exposto.
- Nenhuma dependência adicionada.
- Testes para cada comportamento novo.

Nenhum achado CRITICAL ou HIGH.

### Revisão feita pelo Copilot (Skill code-review)

O Copilot leu a Skill `code-review`, rodou `git diff main...aluno/task-priority-filters` e `mvn test`
(**32 testes, 0 falhas, 0 erros**) e não encontrou nada CRITICAL ou HIGH. Confirmou a arquitetura
Controller → Service → Repository, a aderência ao `AGENTS.md` e que nenhum segredo ou stack trace é exposto.

| Severidade | Arquivo | Achado do Copilot | Decisão |
|---|---|---|---|
| SUGGESTION | `app.js` | O frontend mostra só a mensagem geral ("Dados inválidos") e ignora `data.errors`, então o usuário não sabe qual campo corrigir. | Aceita como melhoria futura: o próprio formulário já impede título curto e prioridade vazia antes de enviar. |
| SUGGESTION | `TaskControllerTest.java` | Falta teste de `PUT` com prioridade desconhecida (`"URGENT"`). | Aceita como melhoria futura: o mesmo tratamento já é testado no `POST`. |
| SUGGESTION | `TaskServiceTest.java` | Falta o caso de título só com espaços (`"   "`) sem status, que deve usar `findAll()`. | Aceita como melhoria futura: os casos vizinhos (título vazio sem status e título em branco com status) já são testados. |

## Aprendizados
- Pedir **análise e plano antes do código** mostrou impactos que passariam despercebidos: o exemplo do README quebrado e o formato de erro para enum inválido.
- Conferir a resposta do Copilot no código vale a pena: no fluxo do `POST`, a conversão pelo Jackson e a validação acontecem antes de o Service ser chamado. Por isso, uma entrada inválida nunca chega ao banco.
- O `AGENTS.md` funciona como contrato: atualizá-lo junto com o código mantém o agente e a equipe alinhados.
- Mock no teste do Service prova a regra de escolha do filtro, mas **não** prova que a busca ignora maiúsculas no banco. Para isso foi preciso o `@DataJpaTest` com H2.
- Separar formatação de mudança funcional em commits diferentes deixa o `git diff` revisável.
- Reproduzir antes de corrigir: o bug de lista duplicada só apareceu com latência simulada, e a evidência (9 itens para 3 tarefas) tornou a correção objetiva.
- Mudanças em arquivos estáticos (`app.js`) só aparecem depois de reiniciar o `mvn spring-boot:run`, e só pode haver uma instância usando a porta 8080 por vez.
- Mensagens de erro genéricas atrapalham a depuração. O status HTTP na aba Rede foi a pista principal.
