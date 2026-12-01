# StudyMatch — Testes de integração Postman (Issue #30)

## Objetivo e âmbito

Validar a API REST integrada com os serviços e PostgreSQL, utilizando asserções automáticas e uma sequência de pedidos dependentes. Os testes não substituem JUnit, JMeter ou OWASP ZAP. Esta versão pressupõe o backend do Sprint 3 integrado, incluindo CSRF e a correção de classificações duplicadas.

## Ficheiros

- `postman/StudyMatch-Sprint3.postman_collection.json` — coleção v2.1, 28 pedidos definidos, com scripts de preparação e `pm.test`.
- `postman/StudyMatch-Local.postman_environment.json` — modelo do ambiente, sem palavra-passe.
- `docs/SPRINT3_POSTMAN.md` — este guia e registo de evidências.

## Preparação

1. Iniciar Docker Desktop. Na raiz do projeto, `cd backend` e executar `docker compose up -d` e `docker compose ps`. Confirmar PostgreSQL saudável.
2. Noutro terminal, na raiz, executar `mvn -f backend/pom.xml spring-boot:run "-Dspring-boot.run.profiles=demo" "-Dspring-boot.run.arguments=--server.address=127.0.0.1"`. O perfil demo deve disponibilizar o curso EI, UC PROG associada à competência PROGRAMMING, e uma conta docente habilitada. Não usar dados reais nem ambiente público.
3. Confirmar `http://localhost:8080/api/health`. O frontend não é necessário.
4. No Postman Desktop, importar a coleção e o modelo de ambiente (Import). Selecionar `StudyMatch - Local (template)`.
5. Definir o valor **local** de `teacherPassword` com a palavra-passe do docente de teste. Confirmar `teacherUsername` e `baseUrl` (sem barra final). Não partilhar o valor nem exportar o ambiente preenchido. O modelo versionado deve continuar com a palavra-passe vazia.
6. Manter o cookie jar ativo. Não adicionar manualmente cookies, autorização Basic ou tokens. A coleção faz GET CSRF, POST login, renova CSRF e utiliza o cookie gerido pelo Postman. Utilizar sempre o mesmo hostname.

## Executar

Selecionar a coleção inteira e abrir Run / Collection Runner. Escolher execução Functional / Local (ou Run manually, consoante a versão), selecionar o ambiente local, manter todos os pedidos selecionados, uma iteração e sem ficheiro de dados. Não persistir as variáveis de execução. Iniciar a execução e verificar o último pedido (`28 - Verificar sessao terminada`, HTTP 401 esperado).

Os scripts utilizam `pm.execution.setNextRequest()` e variáveis temporárias `pm.variables`. Não executar os pedidos isoladamente com Send: os IDs e dados dependem da sequência. A coleção reutiliza estudantes, classificação e contexto existentes, cria apenas os recursos em falta e acrescenta uma geração por execução bem-sucedida. A quantidade de pedidos efetivamente executados depende do estado inicial: numa base sem os dados PM30, 36 pedidos (28 definidos, com oito repetições adicionais do pedido 09); numa repetição completa, 25 pedidos (09, 12 e 18 são dispensados). Uma falha crítica interrompe o fluxo; não interpretar uma execução incompleta como aprovada.

## Cenários e asserções

| Requisito | Pedidos | Resultado esperado |
| --- | --- | --- |
| Operação válida | 09, 12, 18 (quando em falta), 24 | HTTP 201 e dados/IDs corretos; geração sempre executada |
| Operação inválida | 13, 16, 23 | HTTP 409 e mensagem de duplicação; HTTP 400 e erro do nome; HTTP 400 para estratégia inválida |
| Persistência | 10, 14, 19, 21, 25 | Dados consultados coerentes com os dados gravados |
| Workflow completo | 08–25 | Estudante, classificação 16, perfil PROGRAMMING 80/100 com uma evidência, contexto, participantes e geração |
| Group generation | 24–26 | Dois grupos de 4 e 5, nove elegíveis únicos, indicador válido ou null, explicações, leitura persistida igual, histórico preservado |
| Autenticação/sessão | 02–05, 27–28 | CSRF antes e depois do login, professor autenticado, logout e sessão rejeitada |

A comparação da geração consultada com a criação admite diferença de até 1 ms em `generatedAt` devido à precisão de timestamps da base de dados; todos os restantes campos devem coincidir.

## Reprodutibilidade e dados de teste

Estudantes reservados `PM30-01` a `PM30-09`, emails `pm30-01@example.org` a `pm30-09@example.org`, curso EI. Apenas PM30-01 recebe a classificação de 16 em PROG, 2025/2026, semestre 1. Contexto reservado `PM30 - Contexto de integracao`, descrição `Dados ficticios reservados a Issue 30`. O contexto tem a seleção dos nove estudantes substituída em cada execução. Não utilizar esses identificadores para outros dados. Se houver colisão ou alterações inesperadas nos dados reservados, os testes interrompem o fluxo, em vez de apagar ou sobrescrever dados de outros utilizadores.

A coleção não elimina dados nem tenta limpar gerações antigas. O aumento intencional de uma geração por execução comprova o histórico. Executar sequencialmente, sem outras alterações simultâneas no contexto. As contas de alunos criadas pelo serviço ainda utilizam o mecanismo de palavra-passe inicial do ambiente de demonstração; não disponibilizar estas contas publicamente.

## Evidências a recolher após execução

| Execução | Data/commit | Pedidos executados | Asserções aprovadas | Falhas/erros | Resultado |
| --- | --- | ---: | ---: | ---: | --- |
| 1 — criação/reutilização inicial | Por preencher | — | — | — | Pendente |
| 2 — repetição | Por preencher | — | — | — | Pendente |

Registar o resultado final e a presença de 24–28 na execução. Guardar capturas dos totais e da geração (sem credenciais, tokens, cookies ou dados reais). Caso se exporte o relatório do Runner, inspecionar e remover cabeçalhos, corpos de login, cookies, tokens e variáveis sensíveis antes de o colocar no repositório. Nunca versionar o ambiente preenchido. Se a execução falhar, documentar o pedido, código esperado/obtido e a causa, corrigir e executar novamente.

## Estado da validação

Coleção e modelo JSON preparados; sintaxe JavaScript e referências de encaminhamento verificadas estaticamente. A execução contra PostgreSQL local ainda não foi realizada nesta preparação. As contagens de asserções e conclusões só devem ser preenchidas com os resultados observados.

## Referências

- [Issue #30](https://github.com/1230973/studymatch-g01/issues/30)
- [API REST Sprint 3](SPRINT3_API.md)
- [Postman: execução de coleções](https://learning.postman.com/docs/tests-and-scripts/running-collections/intro-to-collection-runs/configure-collection-run/)
- [Postman: encadear pedidos](https://learning.postman.com/docs/tests-and-scripts/running-collections/building-workflows/)

## Resultados da primeira execução

Data: 01/12/2026
Ferramenta: Newman (Postman Collection Runner)
Ambiente: Spring Boot e PostgreSQL local

| Métrica | Resultado |
| --- | ---: |
| Iterações | 1 |
| Pedidos HTTP | 36 |
| Scripts de teste | 36 |
| Scripts de pré-pedido | 2 |
| Asserções aprovadas | 78 |
| Asserções falhadas | 0 |
| Taxa de sucesso | 100% |
| Duração total | 4,6 s |
| Tempo médio de resposta | 45 ms |
| Tempo mínimo de resposta | 3 ms |
| Tempo máximo de resposta | 236 ms |

Os cinco cenários obrigatórios da Issue #30 foram
executados com sucesso.

Foi confirmada a integração entre a API REST, os serviços
de negócio, o algoritmo de matching e a persistência
em PostgreSQL.

A geração distribuiu nove estudantes em dois grupos,
um de quatro e outro de cinco elementos, sem duplicações
nem exclusões indevidas.

Foram também validados os mecanismos de autenticação,
proteção CSRF, prevenção de classificações duplicadas
e preservação do histórico de gerações.

Os tempos apresentados são observações de uma execução
funcional local e não substituem os testes de carga JMeter.

## Resultados da segunda execução — Repetibilidade

Data: 01/12/2026
Ferramenta: Newman
Ambiente: Spring Boot e PostgreSQL local

| Métrica | Resultado |
| --- | ---: |
| Iterações | 1 |
| Pedidos HTTP | 25 |
| Scripts de teste | 25 |
| Scripts de pré-pedido | 2 |
| Asserções aprovadas | 56 |
| Asserções falhadas | 0 |
| Taxa de sucesso | 100% |
| Duração total | 2,5 s |
| Tempo médio de resposta | 17 ms |
| Tempo mínimo de resposta | 3 ms |
| Tempo máximo de resposta | 89 ms |

A segunda execução confirmou a repetibilidade da coleção.

Os nove estudantes, a classificação académica e o
contexto de formação existentes foram reutilizados.

Foi criada apenas uma nova geração de grupos, conforme
previsto pelas regras de negócio, mantendo intacto
o histórico anterior.

A primeira geração validada possuía o ID 8 e a segunda
o ID 9, ambas pertencentes ao contexto de formação 2.

## Correções durante a validação

Na tentativa inicial de execução foi identificado um
conflito na declaração de variáveis JavaScript nos
scripts de teste.

Os scripts foram corrigidos através do isolamento
das variáveis, sem alterações ao backend nem à
proteção CSRF.

As duas execuções completas posteriores passaram
sem falhas.

## Resultados acumulados das execuções finais

| Métrica | Total |
| --- | ---: |
| Execuções completas | 2 |
| Pedidos HTTP | 61 |
| Asserções aprovadas | 134 |
| Asserções falhadas | 0 |
| Cenários obrigatórios validados | 5/5 |

## Conclusão

Os critérios técnicos da Issue #30 foram validados
com sucesso.

A coleção demonstra a integração entre a API REST,
os serviços de negócio, o algoritmo de matching
e a persistência em PostgreSQL.

Foi também confirmada a repetibilidade dos testes,
a rejeição de pedidos inválidos, a prevenção de
classificações duplicadas, a proteção CSRF e a
preservação do histórico de gerações.

Os tempos de resposta registados correspondem a
testes funcionais locais e não substituem os testes
de desempenho e carga realizados através do JMeter.

## Validação de regressão após as melhorias de segurança

Data: 01/12/2026
Branch: integration/25-group-formation

Após as alterações ao mecanismo de criação de contas
e configuração das credenciais de demonstração,
a coleção Postman foi novamente executada com Newman.

| Métrica | Resultado |
|---|---:|
| Iterações | 1 |
| Pedidos executados | 25 |
| Scripts de teste | 25 |
| Scripts de pré-pedido | 2 |
| Asserções aprovadas | 56 |
| Falhas | 0 |
| Tempo total | 2,9 s |
| Tempo médio de resposta | 37 ms |
| Tempo mínimo | 3 ms |
| Tempo máximo | 229 ms |
| Desvio-padrão | 50 ms |

A execução confirmou:

- Autenticação com as novas credenciais do professor.
- Proteção CSRF e manutenção da sessão.
- Consulta dos estudantes e classificações existentes.
- Rejeição de classificações duplicadas.
- Consulta do perfil de competências.
- Validação de pedidos inválidos.
- Formação automática de dois grupos de quatro e cinco alunos.
- Inclusão de todos os estudantes elegíveis exatamente uma vez.
- Persistência da geração com ID 11.
- Preservação do histórico de gerações.
- Invalidação da sessão após logout.

A execução reutilizou os estudantes e o contexto
reservados pelas execuções anteriores.

Uma tentativa anterior falhou com ECONNREFUSED
porque o backend se encontrava desligado.
Após o arranque do servidor, a coleção foi executada
com sucesso, sem necessidade de modificar os testes.

### Resultados acumulados das execuções bem-sucedidas

| Métrica | Total |
|---|---:|
| Execuções bem-sucedidas | 3 |
| Pedidos executados | 86 |
| Asserções aprovadas | 190 |
| Falhas nestas execuções | 0 |

Evidência:
docs/evidence/postman/after-security-fixes.txt

Os resultados dos tempos de resposta não substituem
os ensaios de carga realizados com JMeter.

