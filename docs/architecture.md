# StudyMatch — Arquitetura de software implementada (Sprint 3)

**Estado:** versão integrada local, avaliada em 01/12/2026. A arquitetura mantém a separação de responsabilidades prevista no Sprint 1 e incorpora as funcionalidades realmente implementadas nos Sprints 2 e 3.

## 1. Arquitetura lógica

```mermaid
flowchart TD
    U[Professor ou aluno] --> F[React e Vite]
    F -->|HTTP JSON, sessão e CSRF| S[Spring Security]
    S --> C[REST Controllers e DTOs]
    C --> V[Services e regras de negócio]
    V --> R[Spring Data JPA Repositories]
    R --> P[(PostgreSQL 17)]
    V --> M[Matching e cálculo de competências]
    M --> V
```

O frontend não comunica diretamente com a base de dados. O backend é uma aplicação modular em camadas, não uma arquitetura de microsserviços. O matching faz parte da lógica de negócio do mesmo backend.

## 2. Tecnologias e justificação

| Tecnologia | Responsabilidade e justificação |
|---|---|
| React e Vite | Interface baseada em componentes, gestão de estado e build frontend. |
| Java 17 (alvo) e Spring Boot | API REST, injeção de dependências e serviços testáveis. |
| Spring Security | Autenticação, autorização por papel e proteção dos pedidos. |
| Spring Data JPA e PostgreSQL | Persistência relacional, restrições e transações. |
| Docker Compose | Ambiente de base de dados local reproduzível. |
| Maven e npm | Gestão de dependências e execução de builds e testes. |
| JUnit 5, Mockito e H2 | Testes unitários e de integração isolados. |
| JaCoCo, SonarQube e ESLint | Cobertura e análise da qualidade do código. |
| Postman/Newman, JMeter e OWASP ZAP | Verificação funcional da API, avaliação de carga e segurança (resultados complementares a consolidar). |
| Git e GitHub | Versionamento, colaboração e revisões de Pull Requests. |

## 3. Componentes e responsabilidades

| Camada / componente | Responsabilidade |
|---|---|
| `App.jsx` e componentes React | Login/logout, estudantes, classificações, perfis, Cold Start e apresentação da área adequada ao papel. |
| `GroupFormationPanel` | Gestão de contextos, seleção de participantes, geração e consulta de resultados. |
| `MyGroupsPanel` | Consulta dos grupos atribuídos ao aluno autenticado. |
| Serviços HTTP do frontend | Comunicação com a API, envio de cookies de sessão e cabeçalhos CSRF nos pedidos de alteração. |
| `SecurityConfig`, `CorsConfig`, `AuthController` | Configuração de segurança, origens autorizadas e ciclo de vida da sessão. |
| `AccessControlService` | Verificação de titularidade nos endpoints de dados dos estudantes. |
| Controllers e DTOs | Contrato REST, validação de entrada, respostas e códigos HTTP. |
| `StudentService`, `AcademicRecordService` | Gestão de estudantes, contas e classificações, incluindo prevenção de duplicados. |
| `StudentProfileService`, `ColdStartService` | Cálculo do perfil de competências e gestão das respostas. |
| `GroupFormationContextService`, `ContextParticipantService` | Gestão do contexto e estudantes elegíveis. |
| `AutomaticGroupGenerationService` | Orquestração do matching e gravação do resultado. |
| `GroupSizeCalculator`, `MatchingProfileReader`, `MatchingService`, `GroupBalanceCalculator` | Distribuição determinística, cálculo dos indicadores e produção das explicações. |
| `GroupGenerationService` | Validação final, persistência transacional e histórico. |
| `MyGroupsService` | Consulta dos grupos do estudante identificado pela conta autenticada. |
| Entidades JPA e repositories | Acesso a dados, relações e restrições de integridade. |

## 4. Fluxo de formação de grupos

```mermaid
sequenceDiagram
    actor T as Professor
    participant F as Frontend
    participant C as API de gerações
    participant A as AutomaticGroupGenerationService
    participant M as MatchingService
    participant G as GroupGenerationService
    participant D as PostgreSQL
    T->>F: Seleciona contexto e solicita geração
    F->>C: POST generations, sessão e CSRF
    C->>A: Contexto e estratégia validados
    A->>D: Consultar participantes elegíveis
    A->>M: planGroups(studentNumbers)
    M-->>A: Lista de PlannedGroup
    A->>G: Validar e persistir a geração
    G->>D: Gravação de geração, grupos e membros
    G-->>A: Resultado persistido
    A-->>C: DTO de geração
    C-->>F: HTTP 201 e Location
    F-->>T: Grupos, membros, equilíbrio e explicações
```

A estratégia suportada é `BALANCED_COMPETENCIES`, versão 1.0. O algoritmo privilegia grupos de quatro ou cinco membros, usa competências conhecidas e critérios estáveis de desempate. Se a dimensão for impossível, o pedido é rejeitado. A validação e persistência não dependem exclusivamente do frontend.

O serviço de geração trabalha em contexto transacional e preserva as gerações anteriores. Isto não garante, por si só, uma visão isolada de todos os dados quando há alterações concorrentes de elegíveis ou perfis. Esse cenário necessita de avaliação específica.

## 5. Segurança e fronteiras de confiança

- A API aplica regras de papel antes de autorizar as operações. O aluno não deve aceder aos dados de outro estudante nem às operações de gestão de grupos.
- O endpoint `/api/me/groups` obtém a identidade do estudante a partir da conta autenticada, não de parâmetros escolhidos pelo cliente.
- A sessão HTTP é utilizada pela interface; o login renova o identificador de uma sessão existente e o logout invalida a sessão.
- A proteção CSRF usa um token associado à sessão. O frontend obtém o token por `/api/auth/csrf` e envia o cabeçalho nos pedidos de alteração. CORS permite as origens de desenvolvimento configuradas.
- As contas persistem hashes BCrypt. As credenciais demo vêm de variáveis de ambiente. A criação de estudante devolve uma credencial aleatória individual apenas na resposta de criação, com `Cache-Control: no-store`.
- A ocultação de funcionalidades no React não substitui a autorização no backend.

Limitações: o controlo de acesso deve continuar a ser revisto (incluindo os mecanismos de apoio a utilizadores simulados em testes), não existe recuperação/alteração obrigatória de palavras-passe, e as contas antigas fora das três contas demo ainda carecem de migração. Não existe isolamento de contextos entre diferentes professores. HTTPS, gestão de segredos e endurecimento dos serviços são necessários para utilização fora do ambiente local.

## 6. Testabilidade e qualidade

Os testes unitários isolam dependências quando necessário; os testes de integração exercitam a API, os serviços e o modelo JPA utilizando H2. A execução com `mvn clean verify` gera o relatório JaCoCo. Os testes Postman/Newman exercitam a aplicação real com PostgreSQL. Os testes manuais verificam a interface, as permissões e a preservação dos dados.

As melhorias incluem o refactoring do `MatchingProfileReader`, reforço de testes, correção de dependências e hooks React, proteção CSRF, unicidade das classificações e externalização/geração das credenciais. A análise SonarQube da versão integrada registou 157 testes, 86,8% de cobertura global, 89,0% de linhas, 76,6% de branches, 0,9% de duplicação e Quality Gate aprovado. Ver [relatório de qualidade](SPRINT3_QUALITY.md) e [Postman](SPRINT3_POSTMAN.md) para o âmbito e as evidências.

## 7. Execução e evolução

O ambiente local utiliza PostgreSQL na porta 5432 (configuração predefinida), Spring Boot em localhost:8080 e Vite em localhost:5173. O perfil `test` usa H2; o perfil `demo` inicializa dados de demonstração e requer configuração externa das três credenciais. As instruções de arranque e build estão no [README](../README.md).

A arquitetura inicial previa dilemas situacionais, disponibilidade semanal, preferências de ritmo de trabalho e outras extensões. Estas propostas não foram implementadas na versão avaliada. A implementação atual concentra-se no histórico académico, Cold Start por autoavaliação e matching por competências.

Ver [modelo de domínio](DOMAIN_MODEL.md), [desenho original](SPRINT3_DESIGN.md), [API REST](SPRINT3_API.md) e [algoritmo](SPRINT3_MATCHING.md).
