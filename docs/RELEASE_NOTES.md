# StudyMatch — Release Notes (proposta v1.0.0)

**Estado:** rascunho para revisão da equipa; release e tag ainda não publicadas.

## Visão geral

O StudyMatch permite gerir estudantes e o seu histórico académico, calcular perfis de competências e formar grupos de estudo automaticamente. O Sprint 3 integra a autenticação de professores e alunos, a gestão de contextos, o matching determinístico por competências e a consulta de resultados persistidos.

## Funcionalidades

- Gestão de estudantes, classificações, competências e questionário Cold Start.
- Pesquisa e filtragem de estudantes por curso e ano.
- Sessão autenticada e permissões de professor e aluno.
- Criação de contextos e seleção de estudantes elegíveis.
- Geração automática de grupos de quatro ou cinco membros, sem repetição de participantes.
- Indicadores de equilíbrio, explicações e histórico de gerações.
- Consulta dos grupos atribuídos ao aluno autenticado.

## Melhorias de qualidade

| Problema / evidência | Modificação | Verificação |
|---|---|---|
| Cobertura inicial de branches de 66,67% (82 testes) | 28 casos adicionais de validação e matching | 78,57% e 110 testes na análise do João. |
| Complexidade cognitiva 17 na classe `MatchingProfileReader` | Extract Method | Complexidade cognitiva 14 (redução de 17,65% na classe). |
| Quatro credenciais fixas detetadas pelo SonarQube, classificação E | Credenciais demo externas ao código e credenciais individuais para novos alunos | Zero problemas de segurança reportados, classificação A, testes JUnit e manuais. |
| Cobertura do código novo de 45,1% após a correção de segurança | Oito testes adicionais de `DemoDataConfig` | 88,5% de cobertura do código novo e Quality Gate aprovado. |
| Duplicação de classificações académicas | Restrição de unicidade e atualização confirmada | Testes de duplicação e substituição, validação manual e regressão Postman. |

## Resultados da versão integrada avaliada em 01/12/2026

| Métrica | Resultado |
|---|---:|
| JUnit | 157 aprovados |
| Newman | 190 asserções aprovadas nas três execuções bem-sucedidas |
| Testes manuais de segurança | 10/10 |
| SonarQube Coverage | 86,8% |
| Line Coverage | 89,0% |
| Branch Coverage | 76,6% |
| Duplicação | 0,9% |
| Complexidade ciclomática / cognitiva | 450 / 147 |
| NCLOC | 3833 |
| Quality Gate | Passed |
| Segurança, fiabilidade e manutenibilidade | A; zero problemas reportados |
| JMeter (Baseline / Load 25 VU) | 38,85 / 205,58 req/s; p95 86,60 / 50,20 ms; 0% erros |
| OWASP ZAP 2.16.0 + Teste Manual | 0 alertas High; 5/5 testes manuais aprovados |

As métricas correspondem ao ambiente analisado e devem ser confirmadas para a versão efetivamente publicada. Os detalhes de desempenho e segurança constam de `docs/SPRINT3_PERFORMANCE.md` e `docs/SPRINT3_SECURITY.md`. A ausência de alertas de análise estática ou dinâmica não certifica a segurança do produto.

## Como executar

Clonar o repositório e selecionar a versão a disponibilizar. Seguir as [instruções de instalação, credenciais demo, base de dados e arranque](../README.md). O build backend é executado com `mvn -f backend/pom.xml clean verify` e o build frontend com `npm ci` e `npm run build` na pasta `frontend`.

## Limitações conhecidas

- Matching heurístico, sem garantia de solução ótima; depende da qualidade dos dados e não guarda snapshots integrais dos perfis.
- Apenas a estratégia `BALANCED_COMPETENCIES` está implementada.
- Contas antigas fora do conjunto demo poderão manter credenciais anteriores; não existe recuperação ou alteração obrigatória de palavra-passe.
- A configuração de desenvolvimento não é adequada a produção. A evolução da base de dados necessita de migrações controladas.
- Contextos não são isolados por professor; concorrência na alteração de elegíveis necessita de avaliação adicional.
- Importação de históricos CSV, dilemas situacionais e disponibilidade semanal são propostas não implementadas.

## Antes de publicar no GitHub

- [ ] Validar build e arranque a partir de clone limpo da versão a publicar.
- [ ] Consolidar e interpretar as evidências JMeter e OWASP ZAP; verificar a segurança após integração final.
- [ ] Rever os Pull Requests e integrar a versão acordada em `main`.
- [ ] Confirmar documentação, testes e métricas para o commit final.
- [ ] Confirmar com o docente a dimensão da equipa e ensaiar os 11 cenários de demonstração exigidos.
- [ ] Criar a tag v1.0.0 e publicar a release com as notas revistas, mediante decisão da equipa.

Contribuições: Issue #25 (modelo, API e persistência), #26 (matching), #27 (autenticação), #28 (frontend), #29 (qualidade), #30 (Postman), #31 (JMeter/ZAP), #32 (entrega e documentação).
