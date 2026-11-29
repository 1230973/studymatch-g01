
# StudyMatch — Análise de Qualidade do Software

## 1. Objetivo

Avaliar a qualidade do backend do StudyMatch através
de testes automatizados, JaCoCo e SonarQube.

Issue: #29
Sprint: 3

## 2. Ferramentas

- Java 17
- Maven
- JUnit 5
- Mockito
- JaCoCo 0.8.13
- SonarQube Community Build

## 3. Análise inicial — Baseline JaCoCo

Data: 29/11/2026
Branch: feat/29-quality-metrics

Comando utilizado:

mvn -f backend/pom.xml clean verify

### Resultados

| Métrica | Resultado | Interpretação |
|---|---:|---|
| Line Coverage | 79,48% | 736 de 926 linhas cobertas |
| Branch Coverage | 66,67% | 140 de 210 branches cobertas |
| Linhas não cobertas | 190 | Oportunidades de melhoria |
| Branches não cobertas | 70 | Condições alternativas por testar |
| Testes executados | 82 | Testes unitários e de integração |
| Falhas | 0 | Todos os testes passaram |
| Erros | 0 | Nenhum erro durante os testes |
| Testes ignorados | 0 | Todos os testes foram executados |
| Classes analisadas | 68 | Classes do backend analisadas |
| Tempo de build | 20,352 s | Tempo da execução completa |

## 4. Interpretação dos resultados

A cobertura de linhas apresenta um resultado inicial
de 79,48%.

A cobertura de branches é inferior, com 66,67%,
o que demonstra a existência de caminhos de decisão
ainda não exercitados pelos testes.

A prioridade será reforçar os testes de validação,
casos-limite e condições alternativas.

Os 82 testes foram executados com sucesso, sem
falhas nem erros.

## 5. Objetivos de melhoria propostos

- Atingir pelo menos 80% de Line Coverage.
- Atingir pelo menos 75% de Branch Coverage.
- Manter todos os testes de regressão a passar.
- Reduzir problemas de manutenção identificados
  pelo SonarQube.
- Evitar introduzir regressões.

Estes valores são objetivos definidos para orientar
as melhorias e não limites obrigatórios do enunciado.

## 6. Reproduzir o relatório JaCoCo

Executar na raiz do repositório:

mvn -f backend/pom.xml clean verify

Relatório HTML:

backend/target/site/jacoco/index.html

Relatório XML:

backend/target/site/jacoco/jacoco.xml


## 7. Análise inicial SonarQube

Data: 29/11/2026
SonarQube Community Build: 26.11
SonarScanner Maven: 5.5.0.6356
Branch: feat/29-quality-metrics

### Resultados — Overall Code

| Métrica | Resultado | Interpretação |
|---|---:|---|
| Quality Gate | Passed | Critérios configurados satisfeitos |
| Cyclomatic Complexity | 353 | Complexidade acumulada |
| Cognitive Complexity | 107 | Complexidade de compreensão |
| Duplicated Lines (%) | 1,2% | Duplicação reduzida |
| Maintainability Issues | 0 | Nenhum problema reportado |
| Security Issues | 0 | Nenhum problema reportado |
| Reliability Issues | 0 | Nenhum problema reportado |
| Maintainability Rating | A | Classificação atribuída |
| Security Rating | A | Classificação atribuída |
| Reliability Rating | A | Classificação atribuída |
| Coverage | 80,5% | Cobertura global |
| Line Coverage | 80,9% | Cobertura de linhas |
| Branch Coverage | 78,6% | Cobertura de condições |
| NCLOC | 2801 | Linhas de código não comentadas |
| Testes automatizados | 110 | Todos executados com sucesso |

### Interpretação

O projeto passou no Quality Gate configurado.

A análise não reportou problemas de segurança,
fiabilidade ou manutenção.

A duplicação de código é de 1,2%.

Apesar dos resultados positivos, existem oportunidades
de melhoria na complexidade e organização do código.

A ausência de problemas reportados não garante
a inexistência de defeitos ou vulnerabilidades.

### Métrica adicional

Foi escolhido o número de testes automatizados.

Esta métrica permite acompanhar a evolução da capacidade
de deteção de regressões durante o desenvolvimento.

Após o reforço dos testes, o total aumentou de 82 para 110.

### Limitações

A análise ainda não inclui a integração final
dos Pull Requests de autenticação e frontend.

Os resultados deverão ser novamente recolhidos
sobre a versão final integrada.



## 8. Comparação antes e depois das melhorias

Data: 29/11/2026

Foram acrescentadas duas classes de teste:

- GroupGenerationValidationTest: 21 casos de teste.
- MatchingProfileReaderAdditionalTest: 7 casos de teste.

Os novos testes abrangem metadados inválidos,
estudantes duplicados, grupos inválidos, participantes
não elegíveis e pontuações de competências inválidas.

| Métrica | Antes | Depois | Variação |
|---|---:|---:|---:|
| Line Coverage | 79,48% | 80,89% | +1,41 p.p. |
| Branch Coverage | 66,67% | 78,57% | +11,90 p.p. |
| Linhas não cobertas | 190 | 177 | -13 |
| Branches não cobertas | 70 | 45 | -25 |
| Testes automatizados | 82 | 110 | +28 |
| Falhas | 0 | 0 | Sem regressões detetadas |
| Erros | 0 | 0 | Sem regressões detetadas |
| Cyclomatic Complexity | Pendente | Pendente | Pendente |
| Duplicated Lines (%) | Pendente | Pendente | Pendente |
| Maintainability Issues | Pendente | Pendente | Pendente |

### Interpretação

Os objetivos propostos de 80% de Line Coverage
e 75% de Branch Coverage foram atingidos.

A cobertura de branches aumentou 11,90 pontos
percentuais, demonstrando que os novos testes
exercitam caminhos de decisão anteriormente
não cobertos.

Os 110 testes foram executados com sucesso.

Esta melhoria reforça a robustez e a capacidade
de deteção de regressões, sem modificar o
comportamento do código de produção.

Comando de validação:

mvn -f backend/pom.xml clean verify


## 9. Limitações da análise inicial

A análise inclui o algoritmo de matching e a
persistência de grupos.

Ainda não inclui a integração final do sistema
de autenticação e permissões.

As métricas deverão ser novamente recolhidas
sobre a versão final integrada do projeto.


## 10. Melhoria de manutenibilidade — Refactoring

### Identificação do problema

A análise SonarQube identificou as seguintes classes
com maior complexidade cognitiva:

| Classe | Complexidade ciclomática | Complexidade cognitiva |
|---|---:|---:|
| GroupGenerationService | 42 | 39 |
| MatchingProfileReader | 18 | 17 |
| ColdStartService | 16 | 8 |
| AcademicRecordService | 19 | 7 |
| StudentProfileService | 14 | 6 |

Foi selecionada a classe MatchingProfileReader
para uma melhoria de manutenibilidade.

A classe apresentava métodos com múltiplas
responsabilidades e condições de validação aninhadas.

### Solução aplicada

Foi utilizada a técnica de refactoring Extract Method.

Foram extraídos três métodos:

- normalizeStudentNumber()
- validateSource()
- validateScore()

Esta separação permite reduzir o aninhamento
das condições e melhorar a legibilidade do código.

Não foram alteradas as regras funcionais do matching.

### Resultados da classe

| Métrica | Antes | Depois |
|---|---:|---:|
| Complexidade cognitiva | 17 | 14 |
| Complexidade ciclomática | 18 | 21 |
| Linhas de código | 92 | 103 |

A complexidade cognitiva diminuiu 17,65%.

A complexidade ciclomática acumulada aumentou
devido à introdução de novos métodos.

O aumento do número de linhas constitui uma
contrapartida da maior separação de responsabilidades.

### Resultados globais SonarQube

| Métrica | Antes | Depois |
|---|---:|---:|
| Cyclomatic Complexity | 353 | 356 |
| Cognitive Complexity | 107 | 104 |
| Duplicated Lines (%) | 1,2% | 1,2% |
| Maintainability Issues | 0 | 0 |
| Coverage | 80,5% | 80,5% |
| Line Coverage | 80,9% | 81,0% |
| Branch Coverage | 78,6% | 78,6% |
| NCLOC | 2801 | 2812 |
| Quality Gate | Passed | Passed |

A complexidade cognitiva global diminuiu,
mantendo-se a duplicação e a cobertura global.

O código novo apresentou 100% de cobertura
e 0% de duplicação na análise do refactoring.

Após o commit do refactoring, a análise foi repetida
e o aviso de informação Git blame em falta desapareceu.

O Quality Gate foi novamente confirmado através
da API do SonarQube, com o resultado OK.

## 11. Síntese das melhorias realizadas

### Melhoria 1 — Cobertura e robustez

Foram acrescentados 28 casos de teste para validar
condições alternativas, dados inválidos e casos-limite.

Resultados medidos após o reforço dos testes:

- Testes automatizados: 82 para 110.
- Line Coverage: 79,48% para 80,89%.
- Branch Coverage: 66,67% para 78,57%.
- Branches não cobertas: 70 para 45.

A cobertura de branches aumentou 11,90 pontos
percentuais.

### Melhoria 2 — Design e manutenibilidade

Foi aplicado Extract Method à classe
MatchingProfileReader.

Resultados:

- Complexidade cognitiva da classe: 17 para 14.
- Redução da complexidade cognitiva: 17,65%.
- Complexidade cognitiva global: 107 para 104.
- Quality Gate aprovado.

## 12. Reprodução da análise SonarQube

Ambiente utilizado:

- SonarQube Community Build 26.11.
- SonarScanner Maven 5.5.0.6356.
- JaCoCo 0.8.13.
- Docker Desktop.
- Projeto: studymatch-backend.
- Servidor local: http://localhost:9000.

O token de autenticação deve ser configurado através
da variável de ambiente SONAR_TOKEN.

Executar a partir da raiz do repositório:

mvn -f backend/pom.xml clean verify org.sonarsource.scanner.maven:sonar-maven-plugin:5.5.0.6356:sonar "-Dsonar.projectKey=studymatch-backend" "-Dsonar.projectName=StudyMatch Backend" "-Dsonar.host.url=http://localhost:9000" "-Dsonar.coverage.jacoco.xmlReportPaths=target/site/jacoco/jacoco.xml"

Os resultados podem ser consultados no dashboard:

http://localhost:9000/dashboard?id=studymatch-backend

As credenciais não devem ser armazenadas
no código-fonte nem no GitHub.

## 13. Conclusão

As análises realizadas permitiram identificar
oportunidades de melhoria na cobertura de testes
e na manutenibilidade do backend.

Foram concretizadas duas intervenções sustentadas
por métricas quantitativas.

Os objetivos de cobertura propostos foram atingidos
e o Quality Gate do SonarQube foi aprovado.

A ausência de problemas reportados pelo SonarQube
não garante a inexistência de defeitos.

A análise deve ser repetida após a integração
das restantes funcionalidades do Sprint 3,
para avaliar a versão final do produto.

