# StudyMatch — API REST e integração do Sprint 3

**Issues:** #25 (formação e persistência de grupos), #26 (matching), #27 (autenticação e permissões), #28 (interface) e preparação da #30 (Postman).

**Estado:** versão integrada localmente, 1 de dezembro de 2026. A estratégia implementada é `BALANCED_COMPETENCIES`, versão `1.0` do algoritmo. A integração ainda não foi publicada.

## 1. Ambiente de execução

- Backend: Java 17 como alvo de compilação, Spring Boot, Maven e Spring Data JPA.
- Frontend: React e Vite.
- Persistência local: PostgreSQL 17 através de Docker Compose.
- Testes automatizados: JUnit 5, MockMvc, H2 (perfil `test`) e JaCoCo.
- URL base: `http://localhost:8080/api`.

A partir da raiz do repositório, executar em terminais separados:

```powershell
cd backend
docker compose up -d
docker compose ps
```

```powershell
cd backend
mvn spring-boot:run "-Dspring-boot.run.profiles=demo" "-Dspring-boot.run.arguments=--server.address=127.0.0.1"
```

```powershell
cd frontend
npm.cmd ci
npm.cmd run dev
```

O perfil `demo` é exclusivo para desenvolvimento com dados fictícios. A aplicação está disponível em `http://localhost:5173`. Confirmar a saúde da API em `GET /api/health`. Não eliminar o volume PostgreSQL para testar persistência.

## 2. Autenticação, sessão e CSRF

A API utiliza autenticação com Spring Security, palavras-passe codificadas com BCrypt e sessão HTTP. Os papéis são `ROLE_TEACHER` e `ROLE_STUDENT`.

| Método | Endpoint (relativo a `/api`) | Acesso | Sucesso |
| --- | --- | --- | --- |
| GET | `/health` | Público | 200 |
| GET | `/auth/csrf` | Público | 200 |
| POST | `/auth/login` | Público, com CSRF | 200 |
| GET | `/auth/me` | Autenticado | 200 |
| POST | `/auth/logout` | Autenticado, com CSRF | 200 |

### 2.1. Fluxo de autenticação para clientes REST

1. Enviar `GET /auth/csrf` e conservar o cookie de sessão no cliente.
2. Obter o nome do cabeçalho e o token da resposta JSON. Exemplo ilustrativo:

```json
{
  "headerName": "X-CSRF-TOKEN",
  "parameterName": "_csrf",
  "token": "<token devolvido pela API>"
}
```

3. Enviar `POST /auth/login` com o cookie, o cabeçalho CSRF e `Content-Type: application/json`.

```json
{
  "username": "<utilizador de teste>",
  "password": "<palavra-passe de teste>"
}
```

A resposta inclui `username`, `role`, `studentNumber` (pode ser `null`) e `displayName`.

4. Conservar o cookie atualizado: o identificador da sessão é renovado após a autenticação e o token anterior deixa de ser válido.
5. Obter um novo token com `GET /auth/csrf` antes de enviar pedidos de escrita (`POST`, `PUT`, etc.). Enviar o cabeçalho indicado pela resposta. As consultas `GET` não exigem token CSRF.
6. Para terminar a sessão, obter um token válido e enviar `POST /auth/logout`. A sessão é invalidada.

No Postman, manter o cookie jar ativo, usar sempre o mesmo hostname e não guardar palavras-passe ou tokens reais na coleção versionada. O frontend usa `credentials: 'include'` e obtém tokens através de `csrfService.js`.

### 2.2. Permissões

O professor gere contextos, participantes, gerações e classificações académicas. O aluno consulta os seus próprios grupos através de `/me/groups`; não pode gerir contextos, gerar grupos ou alterar classificações. A autorização é aplicada no backend, não apenas na interface.

## 3. Contextos de formação

Todos os endpoints desta secção são exclusivos do professor.

| Método | Endpoint | Sucesso | Descrição |
| --- | --- | --- | --- |
| POST | `/grouping-contexts` | 201 | Criar contexto |
| GET | `/grouping-contexts` | 200 | Listar contextos |
| GET | `/grouping-contexts/{contextId}` | 200 | Consultar contexto |

Exemplo de criação:

```json
{
  "name": "Projeto de Qualidade de Software",
  "description": "Formação automática de grupos para o Sprint 3."
}
```

O nome é obrigatório (até 150 caracteres) e a descrição é opcional (até 1000 caracteres). A resposta inclui `id`, `name`, `description`, `createdAt` e `createdBy`. Atualmente, `createdBy` pode ser `null`; não constitui um mecanismo de auditoria ou de propriedade individual do contexto. O cabeçalho `Location` identifica o recurso criado.

## 4. Participantes elegíveis

| Método | Endpoint | Sucesso | Acesso |
| --- | --- | --- | --- |
| PUT | `/grouping-contexts/{contextId}/participants` | 200 | Professor |
| GET | `/grouping-contexts/{contextId}/participants` | 200 | Professor |

Exemplo de seleção de nove estudantes fictícios já registados:

```json
{
  "studentNumbers": [
    "2026001", "2026002", "2026003", "2026004", "2026005",
    "2026006", "2026007", "2026008", "2026009"
  ]
}
```

O `PUT` substitui a seleção anterior; não acrescenta os participantes à lista existente. Todos os números são validados antes da alteração. A lista vazia é permitida, mas não permite gerar grupos. Números repetidos (incluindo diferenças de maiúsculas/minúsculas ou espaços) são rejeitados com 400; estudantes ou contextos inexistentes devolvem 404. A resposta é uma lista de objetos com `studentNumber` e `name`.

## 5. Geração automática e histórico

| Método | Endpoint | Sucesso | Acesso |
| --- | --- | --- | --- |
| POST | `/grouping-contexts/{contextId}/generations` | 201 | Professor |
| GET | `/grouping-contexts/{contextId}/generations` | 200 | Professor |
| GET | `/grouping-contexts/{contextId}/generations/{generationId}` | 200 | Professor |

O corpo do pedido de geração é:

```json
{
  "strategy": "BALANCED_COMPETENCIES"
}
```

É a única estratégia suportada nesta versão. Estratégias não suportadas ou distribuições impossíveis devolvem 400. Um contexto inexistente devolve 404. Não é necessário enviar novamente os participantes: o algoritmo usa a seleção persistida no contexto.

### 5.1. Regras da distribuição

- Cada grupo contém exatamente quatro ou cinco estudantes.
- Todos os participantes elegíveis são atribuídos exatamente uma vez por geração.
- Não são incluídos estudantes exteriores à seleção.
- O algoritmo privilegia o menor número possível de grupos e procura equilibrar competências conhecidas.
- Estudantes sem dados académicos podem participar através do Cold Start ou mesmo sem competências conhecidas.

| Participantes | Distribuição esperada |
| ---: | --- |
| 0–3 | Rejeitada |
| 4 | 4 |
| 5 | 5 |
| 6–7 | Rejeitada |
| 8 | 4 + 4 |
| 9 | 5 + 4 |
| 10 | 5 + 5 |
| 11 | Rejeitada |
| 12 | 4 + 4 + 4 |

Consultar [SPRINT3_MATCHING.md](SPRINT3_MATCHING.md) para a descrição da heurística, desempates, cobertura dos dados e cálculo do indicador de equilíbrio. A heurística não garante uma solução globalmente ótima.

### 5.2. Estrutura da resposta

A resposta de criação ou consulta detalhada inclui `id`, `contextId`, `generatedAt`, `algorithmVersion`, `strategy`, `parameters` e `groups`. Cada grupo contém `id`, `groupNumber`, `balanceScore`, `explanation` e `members`. Cada membro contém `studentNumber` e `name`.

O `balanceScore` está na escala 0–100 ou é `null` quando não é calculável. A explicação apresenta informação sobre o equilíbrio e a cobertura dos dados. Os valores do indicador não são notas académicas. Nesta versão, `parameters` pode ser `null`.

Cada pedido de geração bem-sucedido cria uma nova geração e devolve o respetivo `Location`. A consulta da lista devolve resumos com `id`, `contextId`, `generatedAt`, `algorithmVersion`, `strategy` e `groupCount`. A geração detalhada deve pertencer ao contexto indicado; caso contrário, é devolvido 404.

### 5.3. Persistência

O modelo utiliza `GroupFormationContext`, `ContextParticipant`, `GroupGeneration`, `StudentGroup` e `GroupMembership`. A gravação das gerações, grupos e membros é transacional. Alterar a seleção ou gerar novos grupos não elimina as gerações anteriores.

São conservados os membros, os indicadores e as explicações das gerações existentes. Não é guardado um snapshot completo de todos os perfis originais: dados de apresentação associados a estudantes e contextos podem refletir alterações posteriores.

## 6. Consulta de grupos pelo aluno

`GET /me/groups` — acesso exclusivo de `ROLE_STUDENT`; devolve HTTP 200.

A identidade é obtida da sessão autenticada e da conta associada ao estudante, não de um número de estudante fornecido pelo cliente. Uma conta sem associação válida é rejeitada. O resultado é uma lista, ordenada pelas gerações mais recentes, de objetos com:

- `id`, `contextId`, `contextName`, `generationId`, `generatedAt` e `groupNumber`;
- `balanceScore`, `explanation` e `members`.

O aluno só recebe os grupos a que pertence, incluindo gerações anteriores. Quando nunca participou numa geração, recebe `[]`.

## 7. Correção de classificações duplicadas

A validação manual do Sprint 3 revelou que a mesma classificação podia ser registada repetidamente. Isto altera artificialmente o peso das notas no cálculo das competências e pode afetar o matching.

A regra de negócio agora é: **uma classificação por estudante, unidade curricular e ano letivo**, independentemente do semestre. É permitido registar a mesma UC em anos letivos diferentes.

| Método | Endpoint | Sucesso | Acesso |
| --- | --- | --- | --- |
| GET | `/students/{studentNumber}/academic-records` | 200 | Professor ou próprio aluno |
| POST | `/students/{studentNumber}/academic-records` | 201 | Professor |
| PUT | `/students/{studentNumber}/academic-records/{recordId}` | 200 | Professor |

### 7.1. Criar uma classificação

```json
{
  "courseUnitCode": "PROG",
  "grade": 16,
  "academicYear": "2025/2026",
  "semester": 1
}
```

A nota deve estar entre 0 e 20; o semestre deve ser 1 ou 2; o ano deve seguir `AAAA/AAAA`. Um registo repetido devolve 409, sem inserir outra linha. O semestre não contorna a regra de unicidade.

### 7.2. Substituir uma classificação existente

Consultar o histórico para obter o `id` da classificação e os valores atuais. Exemplo: substituir 16 por 18.

```json
{
  "grade": 18,
  "semester": 1,
  "expectedGrade": 16,
  "expectedSemester": 1
}
```

A atualização preserva o ID, o estudante, a UC e o ano letivo. Se o registo não existir ou pertencer a outro estudante, devolve 404. Se a nota ou o semestre tiverem sido alterados entretanto, devolve 409; o cliente deve consultar novamente o histórico antes de repetir a operação.

O frontend apresenta a nota anterior e a nova nota, pedindo confirmação antes da atualização. Cancelar mantém os dados originais. Uma repetição idêntica é comunicada ao professor, sem novo registo. O perfil é recalculado ao consultar a informação atualizada. Os grupos históricos já persistidos não são recalculados.

### 7.3. Integridade e migração de bases existentes

A entidade `AcademicRecord` define a restrição `uk_academic_record_student_uc_year` sobre `student_id`, `course_unit_id` e `academic_year`.

Antes de aplicar a restrição numa base de dados existente, parar o backend, criar uma cópia de segurança e identificar duplicados:

```sql
SELECT student_id, course_unit_id, academic_year,
       COUNT(*) AS total, array_agg(grade ORDER BY id) AS notas
FROM academic_records
GROUP BY student_id, course_unit_id, academic_year
HAVING COUNT(*) > 1;
```

Inspecionar os registos, obter a decisão de qual conservar e corrigir apenas os duplicados autorizados. Não eliminar notas automaticamente, nem assumir que a mais recente ou a mais elevada é correta. Após a resolução, numa transação e apenas se ainda não existir a restrição, executar:

```sql
ALTER TABLE academic_records
ADD CONSTRAINT uk_academic_record_student_uc_year
UNIQUE (student_id, course_unit_id, academic_year);
```

Verificar a restrição em PostgreSQL:

```sql
SELECT conname, pg_get_constraintdef(oid)
FROM pg_constraint
WHERE conrelid = 'academic_records'::regclass
  AND conname = 'uk_academic_record_student_uc_year';
```

A consulta de duplicados deve devolver zero linhas. Conservar a cópia de segurança fora do Git. O projeto usa `ddl-auto: update` para desenvolvimento; esta operação deve ser documentada e aplicada de forma controlada em bases já existentes. Não é uma migração Flyway/Liquibase automatizada.

## 8. Códigos HTTP relevantes

| Código | Significado nesta API |
| --- | --- |
| 200 | Consulta ou atualização concluída |
| 201 | Recurso criado |
| 400 | Pedido inválido, distribuição impossível, estratégia não suportada ou participantes repetidos |
| 401 | Credenciais inválidas ou ausência de autenticação num recurso protegido |
| 403 | Permissões insuficientes ou token CSRF ausente/inválido |
| 404 | Recurso inexistente ou não associado ao contexto/estudante indicado |
| 409 | Duplicação, conflito de atualização ou violação de integridade |

Um pedido de escrita sem CSRF pode receber 403 antes da verificação de autenticação. Para testar exclusivamente permissões, enviar sempre um token válido. O formato exato do corpo de erro pode variar entre Spring Security, validação e tratamento de exceções; os testes devem verificar o código e os campos pertinentes a cada caso.

## 9. Validação e evidências

A partir da raiz:

```powershell
mvn -f backend/pom.xml clean verify
cd frontend
npm.cmd run lint
npm.cmd run build
npm.cmd audit
```

Relatório JaCoCo: `backend/target/site/jacoco/index.html`.

Resultados reportados durante a integração local em 1 de dezembro de 2026: 143 testes JUnit aprovados. Entre os novos testes estão:

| Classe | Cobertura funcional |
| --- | --- |
| `AutomaticGroupGenerationApiTest` | Geração, distribuição, erros e histórico |
| `MyGroupsServiceTest` | Consulta por estudante, ordenação e lista vazia |
| `MyGroupsApiTest` | Identidade, sessão e autorização |
| `CsrfSecurityApiTest` | Sete cenários de CSRF e renovação de sessão |
| `AcademicRecordUniquenessApiTest` | Oito cenários de unicidade, atualização, permissões e perfil |

Foi também reportada validação manual da interface com PostgreSQL. Os resultados H2 não substituem a validação de persistência no PostgreSQL nem testes concorrentes específicos. As métricas finais de cobertura e SonarQube devem ser recolhidas novamente após a integração; as métricas anteriores em [SPRINT3_QUALITY.md](SPRINT3_QUALITY.md) são um ponto de referência histórico.

### 9.1. Cenários propostos para a coleção Postman (#30)

| Cenário | Verificação principal |
| --- | --- |
| 1 — Geração válida | Nove participantes, grupos 5+4, sem duplicados, todos atribuídos |
| 2 — Distribuição impossível | Seis participantes, 400, nenhuma geração criada |
| 3 — Validação de participantes | Estudante repetido ou inexistente, seleção anterior preservada |
| 4 — Histórico e persistência | Duas gerações distintas, consultar a primeira após a segunda |
| 5 — Autorização | Aluno consulta apenas os seus grupos, pedidos de gestão com CSRF válido devolvem 403 |

Estes são cenários planeados; a execução, exportação e evidências Postman são tarefas seguintes. JMeter e OWASP ZAP também devem ser executados sobre a versão integrada.

## 10. Limitações e trabalho pendente

- Credenciais iniciais partilhadas e credenciais demo: rever com o responsável pela autenticação, incluindo contas já existentes. Usar apenas dados fictícios localmente até resolver esta questão.
- Rever outros caminhos de autorização e comportamentos concorrentes, incluindo alteração da seleção durante a geração. A proteção por CSRF não é garantia de segurança global.
- Atualizar o README, changelog e documentação de entrega. Não incluir cópias de bases de dados, cookies, tokens, credenciais privadas ou resultados contendo dados reais.
- Recolher os resultados finais de Postman, JMeter, ZAP, JaCoCo e SonarQube. A aprovação dos testes atuais não certifica ausência de outros defeitos.

## Segurança na criação de estudantes

Endpoint: POST /api/students

Autorização: ROLE_TEACHER

Proteção CSRF: obrigatória.

Resposta de sucesso: HTTP 201 Created.

A resposta mantém os campos anteriores do estudante
e inclui adicionalmente o campo initialPassword.

Este campo contém uma palavra-passe individual
de 32 caracteres, gerada criptograficamente.

A resposta inclui o cabeçalho:

Cache-Control: no-store

A palavra-passe é armazenada na base de dados
através de hash.

Os endpoints de consulta e atualização de estudantes
não devolvem initialPassword nem passwordHash.

A credencial é disponibilizada apenas na resposta
de criação da conta.

Limitações atuais:

- Não existe recuperação de palavras-passe.
- Não existe alteração obrigatória no primeiro login.
- As contas antigas não abrangidas pela atualização
  das contas demo necessitam de uma migração separada.
