# StudyMatch

**Os Mestres do Java — Adaptive Student Group Formation — Software Quality Project**

O StudyMatch é uma aplicação académica full-stack que permite gerir estudantes, classificações e perfis de competências e formar automaticamente grupos de estudo de quatro ou cinco elementos. O professor seleciona os estudantes elegíveis, gera grupos e consulta o histórico de gerações. O aluno pode consultar os seus dados e os grupos que lhe foram atribuídos.

## 1. Evolução do projeto

| Sprint | Funcionalidades implementadas |
|---|---|
| 1 — Fundação | Arquitetura React/Spring Boot/PostgreSQL, API de cursos e estudantes, persistência e workflow GitHub. |
| 2 — Student Profile & Cold Start | Histórico académico, competências, perfil calculado, questionário de autoavaliação, edição, pesquisa e filtros de estudantes. |
| 3 — Group Formation & Quality | Autenticação, autorização, contextos e elegíveis, matching determinístico, persistência e consulta de grupos, indicadores de equilíbrio, testes e melhorias de qualidade. |

Os documentos iniciais de desenho e casos de uso registam propostas históricas da equipa. A implementação atual é descrita em [Modelo de domínio](docs/DOMAIN_MODEL.md), [Arquitetura](docs/architecture.md) e [API REST](docs/SPRINT3_API.md).

## 2. Tecnologias e requisitos

- Git e Apache Maven no PATH.
- JDK 17 ou superior compatível com as ferramentas; o código é compilado para Java 17. A avaliação local de 01/12/2026 utilizou Java 25.0.4.1.
- Spring Boot 3.5.16, Spring Security, Spring Data JPA e PostgreSQL 17.
- Docker Desktop com Docker Compose, para a base de dados local.
- Node.js e npm compatíveis com o Vite 8 e o ESLint utilizado pelo projeto. A instalação é reproduzida com `npm ci` e o `package-lock.json`.
- React, Vite e ESLint; JUnit 5, Mockito e H2 para testes automatizados.
- JaCoCo, SonarQube, Postman/Newman; JMeter e OWASP ZAP para a avaliação complementar da equipa.

## 3. Obter o projeto

```powershell
git clone https://github.com/1230973/studymatch-g01.git
cd studymatch-g01
```

Selecionar a branch ou tag que contém a versão pretendida. A versão integrada avaliada em 01/12/2026 encontrava-se na branch local `integration/25-group-formation`, com as melhorias de segurança no commit `21166c3`. Até à integração e publicação acordadas pela equipa, não se deve assumir que a branch `main` contém estas alterações.

## 4. Executar a aplicação

Os comandos seguintes são apresentados para Windows PowerShell, a partir da raiz do repositório, e destinam-se a um ambiente de desenvolvimento local. Não expor a configuração de demonstração a redes externas.

### 4.1. PostgreSQL

```powershell
docker compose -f backend/compose.yaml up -d
docker compose -f backend/compose.yaml ps
```

Confirmar que o contentor `studymatch-postgres` está em execução e saudável. O volume Docker preserva os dados entre arranques. A configuração predefinida utiliza a porta 5432 e credenciais de desenvolvimento, não adequadas a produção. O backend permite configurar a ligação por `DB_URL`, `DB_USER` e `DB_PASSWORD`.

### 4.2. Credenciais de demonstração

O perfil `demo` prepara o curso `EI`, as unidades curriculares `PROG`, `BD` e `ES`, as competências correspondentes e as contas de exemplo. As palavras-passe são fornecidas em variáveis de ambiente e não estão fixadas no código Java.

| Variável | Utilização |
|---|---|
| `STUDYMATCH_DEMO_TEACHER_PASSWORD` | Conta `professor` |
| `STUDYMATCH_DEMO_STUDENT1_PASSWORD` | Conta `2026001` |
| `STUDYMATCH_DEMO_STUDENT2_PASSWORD` | Conta `2026002` |
| `STUDYMATCH_DEMO_RESET_CREDENTIALS` | Quando `true`, substitui os hashes das três contas demo existentes. Por omissão, não os altera. |

As palavras-passe demo têm um mínimo de 8 caracteres, não podem ser apenas espaços e não podem ultrapassar 72 bytes em UTF-8. Utilizar palavras-passe fortes; recomenda-se que a do professor seja diferente das dos alunos.

No terminal que vai iniciar o backend:

```powershell
function Read-Secret([string]$message) {
    $secret = Read-Host $message -AsSecureString
    return [System.Net.NetworkCredential]::new("", $secret).Password
}

$env:STUDYMATCH_DEMO_TEACHER_PASSWORD = Read-Secret "Professor"
$env:STUDYMATCH_DEMO_STUDENT1_PASSWORD = Read-Secret "Aluno 2026001"
$env:STUDYMATCH_DEMO_STUDENT2_PASSWORD = Read-Secret "Aluno 2026002"
Remove-Item Env:STUDYMATCH_DEMO_RESET_CREDENTIALS -ErrorAction SilentlyContinue
```

As variáveis são válidas para esta sessão PowerShell e os processos nela iniciados. Num novo terminal é necessário configurá-las novamente.

Numa base de dados existente, se for necessário substituir as palavras-passe das três contas demo, fazer previamente uma cópia de segurança, desligar o backend e configurar `STUDYMATCH_DEMO_RESET_CREDENTIALS` com o valor `true` antes de o iniciar. Após confirmar a substituição, parar o backend e remover essa variável antes do arranque seguinte. Não utilizar esta opção permanentemente. O mecanismo não atualiza as restantes contas de alunos.

### 4.3. Backend

No mesmo terminal em que foram definidas as credenciais:

```powershell
mvn -f backend/pom.xml spring-boot:run "-Dspring-boot.run.profiles=demo" "-Dspring-boot.run.arguments=--server.address=127.0.0.1"
```

Aceder a http://localhost:8080/api/health e confirmar o estado da aplicação e da base de dados. Manter o Spring Boot em execução enquanto se utiliza o frontend ou o Newman. Se aparecer `Failed to fetch` ou `ECONNREFUSED`, verificar primeiro se o backend está em execução e acessível na porta 8080.

### 4.4. Frontend

Noutro terminal, a partir da raiz:

```powershell
cd frontend
npm.cmd ci
npm.cmd run dev
```

Abrir http://localhost:5173. Iniciar sessão com a conta demo pretendida e a palavra-passe configurada. Utiliza-se `npm.cmd` no Windows para evitar problemas com a política de execução de scripts PowerShell.

### 4.5. Parar os serviços

Parar Spring Boot e Vite com `Ctrl+C` nos respetivos terminais. Para parar o PostgreSQL:

```powershell
docker compose -f backend/compose.yaml down
```

Não acrescentar `-v` se se pretender conservar a base de dados. As credenciais podem ser removidas da sessão PowerShell quando já não forem necessárias.

## 5. Funcionalidades e regras de negócio

### Gestão académica e perfil

O professor pode registar e editar estudantes, consultar o histórico académico e criar ou corrigir classificações. A pesquisa por nome/número/email e os filtros de curso e ano são realizados na interface.

Cada classificação deve estar entre 0 e 20, ter semestre 1 ou 2, e ano letivo com formato `AAAA/AAAA`. Existe apenas um registo por estudante, unidade curricular e ano letivo. Um POST duplicado devolve HTTP 409. A substituição da classificação existente exige confirmação na interface e validação dos valores anteriores no backend. Unidades curriculares repetidas em anos letivos diferentes são permitidas.

Para bases de dados antigas com duplicados, é necessário fazer backup, identificar e reconciliar os registos de forma explícita e confirmar a restrição de unicidade. O Hibernate `ddl-auto: update` não substitui migrações controladas.

A pontuação académica por competência corresponde à média das classificações associadas multiplicada por 5. A autoavaliação Cold Start, na escala de 1 a 5, é convertida por `(resposta - 1) × 25`. A fonte académica prevalece sobre a autoavaliação; na ausência de ambas a pontuação é `null` (`UNKNOWN`), não zero. O perfil é calculado a cada consulta.

### Formação automática de grupos

O professor cria um contexto, seleciona os estudantes elegíveis e solicita uma geração com a estratégia `BALANCED_COMPETENCIES` (algoritmo 1.0). A distribuição privilegia o menor número de grupos possível, todos com quatro ou cinco elementos. Totais impossíveis são rejeitados com HTTP 400. Cada elegível pertence exatamente a um grupo em cada geração.

O algoritmo usa as competências conhecidas e desempates determinísticos; o indicador de equilíbrio compara médias de competências e não é uma nota de desempenho. Sem informação suficiente, o indicador pode ser nulo. Cada geração, os seus grupos, membros e explicações são persistidos numa transação, mantendo o histórico. Não se trata de um snapshot integral dos perfis académicos.

Consultar [Algoritmo de matching](docs/SPRINT3_MATCHING.md) para detalhes de cálculo e limitações.

### Autenticação e permissões

O backend utiliza Spring Security, sessão HTTP, verificação de papel e titularidade, BCrypt para armazenamento de hashes e proteção CSRF nos pedidos de alteração. O frontend utiliza pedidos com credenciais de sessão e token CSRF. A sessão é renovada no login e invalidada no logout.

| Operação | Professor | Aluno |
|---|---|---|
| Gerir estudantes e classificações | Sim | Não |
| Consultar dados académicos e perfis | Sim | Apenas os próprios |
| Responder ao Cold Start | Disponível na gestão de estudantes | Apenas os próprios dados |
| Criar contextos, definir elegíveis e gerar grupos | Sim | Não |
| Consultar histórico de gerações | Sim | Não através dos endpoints de gestão |
| Consultar os próprios grupos | Não aplicável | Sim, através de `/api/me/groups` |

Novos alunos recebem uma palavra-passe individual aleatória de 32 caracteres, gerada com `SecureRandom`. O campo `initialPassword` é disponibilizado ao professor na resposta HTTP 201 da criação, com `Cache-Control: no-store`; não aparece nas consultas. O professor deve guardar e entregar a credencial de forma segura. Não existe ainda recuperação de credenciais nem alteração obrigatória no primeiro login.

## 6. API e documentação

- [Contratos REST, autenticação e erros](docs/SPRINT3_API.md)
- [Documentação do backend](backend/README.md)
- [Modelo de domínio implementado](docs/DOMAIN_MODEL.md)
- [Arquitetura implementada](docs/architecture.md)
- [Perfil académico](backend/docs/student-profile.md) e [Cold Start](backend/docs/cold-start.md)
- [Algoritmo de matching](docs/SPRINT3_MATCHING.md)
- [Desenho inicial do Sprint 3 — histórico](docs/SPRINT3_DESIGN.md)
- [Casos de uso conceptuais iniciais — histórico](docs/USE_CASES.md)

Com exceção dos endpoints públicos de saúde, login e obtenção de CSRF, as operações requerem autenticação conforme a API. Os exemplos de pedidos devem respeitar a sessão e a proteção CSRF. Para pedidos reproduzíveis, utilizar a coleção Postman documentada.

## 7. Build e validação

A partir da raiz:

```powershell
mvn -f backend/pom.xml clean verify
cd frontend
npm.cmd ci
npm.cmd run lint
npm.cmd run build
npm.cmd audit
cd ..
```

Os testes do backend utilizam H2 e não necessitam da base de dados PostgreSQL. O relatório JaCoCo é gerado em `backend/target/site/jacoco/`. O build frontend é gerado em `frontend/dist/`.

Para a coleção Postman, manter o backend demo em execução e seguir [SPRINT3_POSTMAN.md](docs/SPRINT3_POSTMAN.md). As credenciais não devem constar nos ficheiros exportados, relatórios ou capturas de ecrã.

### Resultados locais de 01/12/2026

| Métrica | Resultado observado |
|---|---:|
| JUnit | 157 testes aprovados |
| Newman | 190 asserções aprovadas em três execuções bem-sucedidas (78 + 56 + 56) |
| Testes manuais de segurança | 10/10 aprovados |
| SonarQube Coverage | 86,8% |
| SonarQube Line Coverage | 89,0% |
| SonarQube Branch Coverage | 76,6% |
| SonarQube New Code Coverage | 88,5% na análise após os testes adicionais |
| Duplicação SonarQube | 0,9% |
| Problemas reportados pelo SonarQube | 0; classificações A |
| Quality Gate | Passed |
| ESLint / npm audit | Sem erros ou avisos ESLint; 0 vulnerabilidades reportadas na auditoria realizada |
| JMeter (Baseline / Load 25 VU) | 123 req (38,85 req/s, média 24,53 ms, p95 86,60 ms, 0% erros) / 1075 req (205,58 req/s, média 16,59 ms, p95 50,20 ms, 0% erros) |
| OWASP ZAP 2.16.0 + Teste Manual | 0 alertas High; 5/5 testes manuais de controlo de acesso/CSRF aprovados |

Os resultados são relativos às versões e configurações analisadas; não constituem garantia de ausência de vulnerabilidades. Consultar [SPRINT3_QUALITY.md](docs/SPRINT3_QUALITY.md), [SPRINT3_PERFORMANCE.md](docs/SPRINT3_PERFORMANCE.md), [SPRINT3_SECURITY.md](docs/SPRINT3_SECURITY.md) e as [evidências](docs/evidence/). As medições Newman não substituem JMeter.

## 8. Limitações e preparação da entrega

- Matching heurístico, sem garantia de ótimo global; a qualidade depende dos dados disponíveis.
- Existe uma estratégia de formação suportada. Contextos sem controlo de titularidade individual do professor; o campo `createdBy` ainda não constitui uma auditoria efetiva.
- Não existe um snapshot completo dos perfis usados em cada geração. Alterações concorrentes de elegíveis durante a geração carecem de validação específica.
- Não existem recuperação de palavras-passe nem alteração obrigatória no primeiro login; contas antigas fora das três contas demo podem conservar credenciais anteriores.
- Configuração local de desenvolvimento; não constitui um ambiente de produção endurecido.
- Importação de históricos CSV, disponibilidade semanal, ritmo de trabalho e dilemas situacionais são propostas não implementadas nesta versão.
- Resultados JMeter e OWASP ZAP, revisão dos PRs e publicação da release dependem da consolidação da equipa. Confirmar também com o docente a dimensão autorizada da equipa e ensaiar os cenários obrigatórios de demonstração.

## 9. Processo de desenvolvimento e versões

Issue → Branch → Implementação → Pull Request → Review → Merge. Cada Pull Request deve ser revisto por outro elemento da equipa antes da integração em `main`.

- [Workflow](WORKFLOW.md)
- [Histórico de alterações](CHANGELOG.md)
- [Notas de release — proposta v1.0.0](docs/RELEASE_NOTES.md)
- [Repositório](https://github.com/1230973/studymatch-g01)

A release só deverá ser publicada depois de validada a versão final pela equipa.
