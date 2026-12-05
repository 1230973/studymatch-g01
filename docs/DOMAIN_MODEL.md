# StudyMatch — Modelo de domínio implementado (Sprint 3)

**Estado:** versão integrada local, avaliada em 01/12/2026. Este documento descreve o modelo efetivamente utilizado, distinguindo-o do desenho conceptual inicial. As propostas anteriores permanecem no histórico Git, nos casos de uso iniciais e no [desenho do Sprint 3](SPRINT3_DESIGN.md).

## 1. Entidades persistentes

| Entidade | Atributos principais | Responsabilidade |
|---|---|---|
| `DegreeCourse` | `id`, `code`, `name`, `totalCredits` | Identificar um curso superior. |
| `Student` | `id`, `studentNumber`, `name`, `institutionalEmail`, `enrolledYear`, `degreeCourse` | Dados do estudante e curso associado. |
| `CourseUnit` | `id`, `code`, `name`, `competency` | Unidade curricular associada a uma competência. |
| `AcademicRecord` | `id`, `student`, `courseUnit`, `grade`, `academicYear`, `semester` | Classificação de uma UC num ano letivo. |
| `Competency` | `id`, `code`, `name` | Competência avaliada. |
| `ColdStartAnswer` | estudante, competência, resposta de autoavaliação | Informação inicial na ausência de notas. |
| `UserAccount` | `id`, `username`, `passwordHash`, `role`, `enabled`, `student` | Identidade de autenticação e papel de acesso. |
| `GroupFormationContext` | `id`, `name`, `description`, `createdAt`, `createdBy` | Atividade para formação de grupos. |
| `ContextParticipant` | `id`, `context`, `student` | Estudante elegível num contexto. |
| `GroupGeneration` | `id`, `context`, `generatedAt`, `algorithmVersion`, `strategy`, `parameters` | Execução de formação de grupos e respetivos metadados. |
| `StudentGroup` | `id`, `generation`, `groupNumber`, `balanceScore`, `explanation` | Grupo persistido com indicador e justificação. |
| `GroupMembership` | `id`, `generation`, `studentGroup`, `student` | Associação de um estudante a um grupo numa geração. |

O perfil de competências é calculado a partir dos registos académicos e das respostas Cold Start. Não existe uma tabela separada com snapshots completos de perfis. `PlannedGroup` é um resultado intermédio do algoritmo, não uma entidade persistente.

## 2. Relações do modelo

```mermaid
classDiagram
    direction TB
    DegreeCourse "1" <-- "0..*" Student : curso
    Student "1" <-- "0..*" AcademicRecord : classificações
    CourseUnit "1" <-- "0..*" AcademicRecord : unidade curricular
    Competency "0..1" <-- "0..*" CourseUnit : competência
    Student "1" <-- "0..*" ColdStartAnswer : respostas
    Competency "1" <-- "0..*" ColdStartAnswer : competência
    Student "0..1" <-- "0..1" UserAccount : conta associada
    GroupFormationContext "1" <-- "0..*" ContextParticipant : elegíveis
    Student "1" <-- "0..*" ContextParticipant : estudante
    GroupFormationContext "1" <-- "0..*" GroupGeneration : histórico
    GroupGeneration "1" <-- "0..*" StudentGroup : grupos
    GroupGeneration "1" <-- "0..*" GroupMembership : geração
    StudentGroup "1" <-- "0..*" GroupMembership : membros
    Student "1" <-- "0..*" GroupMembership : estudante
```

As cardinalidades representam as associações persistentes. Numa geração válida, as regras de negócio exigem pelo menos um grupo e exatamente quatro ou cinco membros por grupo; uma geração inválida não deve ser persistida. Uma conta docente não necessita de estudante associado.

## 3. Integridade e regras académicas

- Identificadores de estudante, email institucional e códigos de referência são sujeitos às validações do modelo e serviços.
- Uma classificação deve estar entre 0 e 20; semestre 1 ou 2; ano letivo no formato `AAAA/AAAA`.
- Um registo académico por combinação estudante/UC/ano letivo. Um POST duplicado devolve HTTP 409, mesmo com semestre diferente. Uma alteração confirmada atualiza o registo existente; os valores anteriores são validados para evitar substituições desatualizadas.
- Uma resposta Cold Start por estudante e competência. A atualização não cria uma segunda resposta.
- A pontuação académica é a média das notas associadas à competência × 5. A autoavaliação usa `(rating - 1) × 25`. As fontes são `ACADEMIC`, `COLD_START` e `UNKNOWN`; a última tem pontuação nula, não zero.

## 4. Integridade da formação de grupos

- `ContextParticipant`: unicidade de contexto + estudante.
- `StudentGroup`: unicidade de geração + número de grupo.
- `GroupMembership`: unicidade de geração + estudante. A geração deve ser consistente com o grupo associado.
- A seleção de participantes deve rejeitar estudantes inexistentes e identificadores repetidos.
- Cada elegível aparece exatamente uma vez em cada geração; todos os grupos têm quatro ou cinco membros. Totais sem distribuição possível originam HTTP 400.
- Geração, grupos e membros são guardados numa transação, após validações. O histórico anterior permanece consultável.
- O indicador de equilíbrio e a explicação são armazenados com o grupo; podem continuar a ser consultados após alterações dos perfis. Não são um snapshot completo dos dados de origem.

## 5. Identidade e segurança

Os papéis são `ROLE_TEACHER` e `ROLE_STUDENT`. O nome de utilizador é único e a associação de conta a estudante é individual. As palavras-passe são guardadas como hashes BCrypt. Novas contas de aluno recebem credenciais aleatórias; o valor em texto simples é devolvido apenas no DTO de criação e não pertence ao modelo persistente.

A autorização é feita na camada de segurança e nos serviços, não apenas no frontend. A consulta `/api/me/groups` deriva a identidade do aluno da sessão autenticada. O modelo inclui `createdBy` nos contextos, mas o preenchimento efetivo deste campo e a segregação dos contextos por professor ainda não constituem um mecanismo de auditoria ou titularidade implementado.

## 6. Âmbito e limitações

O domínio conceptual inicial previa inscrições/tentativas de avaliação separadas, ponderações por UC, dilemas situacionais, disponibilidade semanal e preferências de ritmo de trabalho. Esses conceitos não são apresentados como entidades implementadas. O Sprint 2 utilizou `AcademicRecord` e `ColdStartAnswer`; o Sprint 3 utiliza os contextos, participantes, gerações, grupos e membros descritos acima.

O esquema de desenvolvimento é atualizado pelo Hibernate. Em bases antigas, é necessário reconciliar duplicados antes de aplicar novas restrições de unicidade. Migrações versionadas e garantias específicas de concorrência na alteração da seleção de elegíveis são pontos de evolução.

Ver [Arquitetura](architecture.md), [API REST](SPRINT3_API.md) e [Matching](SPRINT3_MATCHING.md).
