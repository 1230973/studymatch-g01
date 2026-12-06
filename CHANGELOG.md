# Changelog — StudyMatch

Este ficheiro regista a evolução do produto ao longo dos sprints. A versão 1.0.0 é uma proposta de release, ainda não publicada à data desta preparação.

## [Unreleased] — Sprint 3 / proposta v1.0.0

### Adicionado

- Autenticação com contas de professor e aluno e autorização por papel/titularidade.
- Contextos de formação, seleção de estudantes elegíveis e histórico de gerações.
- Matching determinístico por competências, com grupos de quatro ou cinco membros, indicador de equilíbrio e explicações.
- Persistência transacional de gerações, grupos e membros, sem duplicação de estudantes na mesma geração.
- Interface de gestão de grupos pelo professor e consulta dos próprios grupos pelo aluno.
- Coleção Postman/Newman com asserções e documentação dos cenários de integração.
- Proteção CSRF nos pedidos de alteração e validação da sessão.
- Geração de credenciais aleatórias individuais para novas contas e testes de segurança.
- Relatórios e evidências JaCoCo/SonarQube, testes automatizados adicionais e documentação técnica.

### Alterado

- Refactoring do `MatchingProfileReader` através de extração de métodos.
- Dependências npm atualizadas; correção do aviso React Hooks.
- Credenciais das contas demo configuradas através de variáveis de ambiente.
- Resposta de criação de estudante com `initialPassword` e cabeçalho `Cache-Control: no-store`.
- Documentação de execução, domínio, arquitetura e API alinhada com a implementação.

### Corrigido

- Prevenção de classificações duplicadas por estudante, UC e ano letivo.
- Substituição confirmada de classificações, com validação dos valores anteriores e preservação do registo.
- Proteção de operações de professor, consulta de grupos do próprio aluno e ciclo de vida das sessões.
- Remoção das quatro credenciais fixas detetadas pelo SonarQube na aplicação Java.

### Validação local em 01/12/2026

- 157 testes JUnit aprovados.
- 190 asserções Newman aprovadas em três execuções bem-sucedidas, sem falhas nessas execuções.
- 10 testes manuais de segurança aprovados.
- SonarQube: 86,8% de cobertura global, 89,0% de linhas, 76,6% de branches, 0,9% de duplicação; Quality Gate aprovado e zero problemas reportados nas categorias analisadas.
- Build backend/frontend e ESLint bem-sucedidos; auditoria npm sem vulnerabilidades reportadas na execução realizada.
- JMeter (05/12/2026): Baseline 123 pedidos (média 24,53 ms, p95 86,60 ms, 38,85 req/s, 0% erros) e Load Test 25 VU com 1075 pedidos (média 16,59 ms, p95 50,20 ms, 205,58 req/s, 0% erros).
- OWASP ZAP 2.16.0 (05/12/2026): 0 alertas High; 5/5 testes manuais de segurança (autorização, IDOR, CSRF e sessão) aprovados.

As evidências detalhadas constam de `docs/`. Antes da release, confirmar validação a partir de clone limpo, revisão dos PRs e cenários de demonstração. As credenciais das restantes contas antigas, a recuperação de palavras-passe e o endurecimento para produção são limitações pendentes.

## Sprint 2 — Student Profile & Cold Start

- Gestão e edição dos dados académicos dos estudantes.
- Registo e consulta de classificações.
- Unidades curriculares e competências associadas.
- Perfil de competências calculado a partir das classificações académicas.
- Questionário Cold Start com autoavaliação e prioridade das evidências académicas.
- Pesquisa e filtros de estudantes na interface.
- Testes JUnit, integração frontend/backend e documentação do domínio académico.

## Sprint 1 — Fundação full-stack

- Configuração inicial de React/Vite, Spring Boot, Maven e PostgreSQL/Docker Compose.
- API de cursos e estudantes e primeira integração full-stack com persistência.
- Modelo conceptual, arquitetura inicial, casos de uso e workflow GitHub.
- Preparação da estrutura para evolução nos sprints seguintes.
