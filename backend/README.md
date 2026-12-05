# StudyMatch — Backend (Sprints 1 a 3)

Backend Java/Spring Boot do projeto StudyMatch. Expõe uma API REST com persistência Spring Data JPA e PostgreSQL, autenticação, autorização, perfil de competências e formação automática de grupos.

## 1. Executar

A partir da raiz do repositório, seguir as [instruções completas de arranque](../README.md#4-executar-a-aplicação), incluindo o PostgreSQL e as variáveis de ambiente das três contas demo. Depois:

```powershell
mvn -f backend/pom.xml spring-boot:run "-Dspring-boot.run.profiles=demo" "-Dspring-boot.run.arguments=--server.address=127.0.0.1"
```

O backend fica acessível em http://localhost:8080. O endpoint público `/api/health` permite verificar a disponibilidade. As operações protegidas requerem autenticação e, para pedidos de alteração, o token CSRF. As variáveis de ligação à BD são `DB_URL`, `DB_USER` e `DB_PASSWORD`; a configuração predefinida é apenas de desenvolvimento.

O perfil `demo` prepara o curso EI, as UCs PROG, BD e ES, as competências e três contas demo. As palavras-passe destas contas são configuradas externamente. Não utilizar a configuração de desenvolvimento em produção.

## 2. API REST

A descrição completa de contratos, payloads, papéis, códigos HTTP e exemplos encontra-se em [SPRINT3_API.md](../docs/SPRINT3_API.md). As operações principais são:

| Área | Operações |
|---|---|
| Autenticação | `GET /api/auth/csrf`, `POST /api/auth/login`, `GET /api/auth/me`, `POST /api/auth/logout` |
| Cursos e estudantes | `GET`/`POST /api/degree-courses`; `GET`/`POST /api/students`; `GET`/`PUT /api/students/{studentNumber}` |
| Histórico | `GET`/`POST /api/students/{studentNumber}/academic-records`; `PUT /api/students/{studentNumber}/academic-records/{recordId}` |
| Competências | `GET /api/course-units`, `GET /api/competencies`, `GET /api/students/{studentNumber}/profile` |
| Cold Start | `GET /api/cold-start/questions`; `GET`/`POST /api/students/{studentNumber}/cold-start` |
| Contextos | `GET`/`POST /api/grouping-contexts`; `GET /api/grouping-contexts/{contextId}` |
| Elegíveis | `GET`/`PUT /api/grouping-contexts/{contextId}/participants` |
| Gerações | `GET`/`POST /api/grouping-contexts/{contextId}/generations`; `GET /api/grouping-contexts/{contextId}/generations/{generationId}` |
| Grupos do aluno | `GET /api/me/groups` |

Não utilizar exemplos de pedidos sem sessão e CSRF para endpoints protegidos. A coleção [Postman](../docs/SPRINT3_POSTMAN.md) fornece um fluxo de integração reproduzível.

## 3. Regras e modelo

- Classificações 0–20, semestres 1 ou 2, ano letivo `AAAA/AAAA`; uma classificação por estudante, UC e ano letivo. Duplicados devolvem HTTP 409. A substituição usa os valores anteriores para detetar alterações concorrentes.
- Perfil calculado: média académica × 5; Cold Start `(rating - 1) × 25`; fontes `ACADEMIC`, `COLD_START`, `UNKNOWN` por ordem de prioridade. Uma pontuação desconhecida é nula. Ver [perfil](docs/student-profile.md) e [Cold Start](docs/cold-start.md).
- A criação de uma conta de estudante devolve `initialPassword` apenas na resposta HTTP 201, sem armazenamento em cache; a base de dados recebe o hash BCrypt.
- Matching `BALANCED_COMPETENCIES`, versão 1.0: grupos de quatro ou cinco membros, inclusão única dos elegíveis, rejeição de totais impossíveis e persistência transacional. Ver [matching](../docs/SPRINT3_MATCHING.md).
- O [modelo de domínio](../docs/DOMAIN_MODEL.md) e a [arquitetura](../docs/architecture.md) descrevem as entidades, serviços e limitações reais.

## 4. Estrutura

```text
src/main/java/pt/studymatch/backend/
  config/       # Segurança, CORS e dados demo
  controller/   # Endpoints REST
  dto/          # Pedidos e respostas
  exception/    # Erros da aplicação
  model/        # Entidades persistentes
  repository/   # Spring Data JPA
  service/      # Regras de negócio e matching
src/test/       # Testes unitários e de integração
```

## 5. Build e testes

Na raiz do repositório:

```powershell
mvn -f backend/pom.xml clean verify
```

O Maven compila para Java 17, executa JUnit/Mockito e testes de integração H2, empacota o JAR e gera JaCoCo em `backend/target/site/jacoco/`.

A avaliação local de 01/12/2026 registou 157 testes aprovados e Quality Gate SonarQube aprovado. Consultar [resultados e evidências](../docs/SPRINT3_QUALITY.md). A análise estática não garante ausência de vulnerabilidades; JMeter e OWASP ZAP são avaliações complementares.

## 6. Limitações

O Hibernate atualiza o esquema em desenvolvimento (`ddl-auto: update`), mas não substitui migrações versionadas. Bases antigas com classificações duplicadas necessitam de reconciliação e verificação da restrição de unicidade. A estratégia de matching é heurística, não existe snapshot integral dos perfis, nem recuperação ou alteração obrigatória de palavras-passe. As contas antigas fora do conjunto demo poderão ainda necessitar de substituição das credenciais.
