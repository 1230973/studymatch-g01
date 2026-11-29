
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
- SonarQube Community Build (análise pendente)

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

## 7. Análise SonarQube

Pendente.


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
