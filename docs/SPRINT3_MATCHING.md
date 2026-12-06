
# StudyMatch — Algoritmo de Matching

## 1. Objetivo

O algoritmo de matching tem como objetivo distribuir automaticamente
os estudantes elegíveis em grupos de 4 ou 5 elementos, procurando
equilibrar as competências académicas entre os grupos.

A solução foi desenvolvida no âmbito da Issue #26 do Sprint 3.

## 2. Requisitos

- Todos os estudantes elegíveis devem ser atribuídos.
- Nenhum estudante pode pertencer a mais do que um grupo.
- Cada grupo deve ter exatamente 4 ou 5 elementos.
- Distribuições matematicamente impossíveis devem ser rejeitadas.
- As competências dos estudantes devem influenciar a distribuição.
- Os resultados devem ser determinísticos para os mesmos dados.
- Cada grupo deve apresentar uma explicação e, quando existirem
  dados conhecidos, um indicador de equilíbrio.

## 3. Arquitetura

A implementação está dividida nas seguintes classes:

| Classe | Responsabilidade |
|---|---|
| GroupSizeCalculator | Calcular os tamanhos dos grupos |
| MatchingStudentProfile | Representar as competências conhecidas |
| MatchingProfileReader | Consultar e preparar os perfis |
| MatchingService | Executar a distribuição dos estudantes |
| GroupBalanceCalculator | Calcular o equilíbrio e as explicações |
| PlannedGroup | Representar o resultado para persistência |

Esta separação de responsabilidades facilita os testes,
a manutenção e a evolução do algoritmo.

O matching reutiliza o StudentProfileService desenvolvido
no Sprint 2.

## 4. Cálculo dos tamanhos dos grupos

A distribuição deve satisfazer a equação:

4a + 5b = n

Onde:

- a: número de grupos de 4 estudantes.
- b: número de grupos de 5 estudantes.
- n: número total de estudantes elegíveis.

O algoritmo privilegia o menor número possível de grupos.

Inicialmente, calcula o número de grupos arredondando n/5
por excesso. Depois, determina quantos grupos devem ter
4 elementos para distribuir todos os estudantes.

### Exemplos

| Estudantes | Distribuição |
|---:|---|
| 4 | 4 |
| 5 | 5 |
| 6 | Impossível |
| 7 | Impossível |
| 8 | 4 + 4 |
| 9 | 5 + 4 |
| 10 | 5 + 5 |
| 11 | Impossível |
| 12 | 4 + 4 + 4 |
| 20 | 5 + 5 + 5 + 5 |
| 23 | 5 + 5 + 5 + 4 + 4 |

## 5. Origem das competências

O algoritmo utiliza os perfis de competências do Sprint 2.

### ACADEMIC

A pontuação é obtida a partir da média das classificações
académicas associadas à competência.

A classificação é convertida da escala de 0 a 20
para uma escala de 0 a 100.

### COLD_START

Quando não existem classificações académicas, é utilizada
a resposta ao questionário Cold Start.

A conversão utiliza a fórmula:

score = (rating - 1) * 25

### UNKNOWN

Representa uma competência sem informação disponível.

As competências desconhecidas são excluídas dos cálculos.

Uma pontuação desconhecida não é equivalente a zero.

### Decisão de implementação

As pontuações ACADEMIC e COLD_START têm o mesmo peso
no algoritmo de matching.

A prioridade das classificações académicas sobre o Cold Start
é garantida pelo StudentProfileService.

## 6. Estratégia de matching

A estratégia utilizada é uma heurística determinística
de equilíbrio por competências.

### Etapas

1. Validar o número de estudantes.
2. Validar os identificadores e rejeitar duplicados.
3. Consultar os perfis de competências.
4. Calcular a média global de cada competência conhecida.
5. Ordenar os estudantes por média individual decrescente.
6. Criar os grupos com as capacidades calculadas.
7. Avaliar o impacto da colocação de cada estudante.
8. Selecionar o grupo disponível com menor custo.
9. Calcular os indicadores e explicações finais.
10. Devolver a lista de PlannedGroup.

### Custo de colocação

Para cada competência conhecida, calcula-se o desvio
da pontuação do estudante relativamente à média global.

O custo considera a diferença entre o quadrado do
desvio acumulado normalizado antes e depois da colocação.

Para cada competência:

d = pontuação do estudante - média global

custo = ((D + d) / C)^2 - (D / C)^2

Onde:

- D: desvio acumulado da competência no grupo.
- d: desvio do estudante relativamente à média global.
- C: capacidade máxima do grupo.

O custo total corresponde à soma dos custos das
competências conhecidas do estudante.

É selecionado o grupo disponível com menor custo.

### Critérios de seleção

1. Capacidade disponível.
2. Menor custo de colocação.
3. Menor taxa de ocupação.
4. Menor índice do grupo.

### Desempates

Estudantes com a mesma média são ordenados pelo
número de estudante.

Os grupos são selecionados utilizando critérios
estáveis, sem recorrer a valores aleatórios.

Os estudantes sem competências conhecidas são
processados no final.

## 7. Indicador de equilíbrio

O indicador de equilíbrio compara as médias das
competências conhecidas de cada grupo com as
respetivas médias globais.

A fórmula utilizada é:

Equilíbrio = 100 - desvio médio absoluto

### Exemplo

| Competência | Média global | Média do grupo | Desvio |
|---|---:|---:|---:|
| Programação | 70 | 75 | 5 |
| Bases de Dados | 60 | 65 | 5 |
| Engenharia de Software | 80 | 70 | 10 |

Desvio médio = (5 + 5 + 10) / 3 = 6,67

Indicador de equilíbrio = 93,33

O resultado é arredondado a duas casas decimais.

Um indicador mais elevado significa que as competências
conhecidas do grupo estão mais próximas das médias globais.

O indicador não representa uma classificação do
desempenho académico do grupo.

Quando não existem competências conhecidas,
o indicador é null.

## 8. Cobertura dos dados

A cobertura dos dados complementa o indicador de equilíbrio.

Cobertura = (pontuações conhecidas / pontuações possíveis) * 100

O número de pontuações possíveis corresponde ao número
de membros do grupo multiplicado pelo número de competências
com informação conhecida na população elegível.

Esta métrica permite distinguir um grupo equilibrado
com informação completa de um grupo aparentemente
equilibrado com poucos dados disponíveis.

Não deve ser confundida com a cobertura de testes JaCoCo.

## 9. Explicação automática

Cada grupo apresenta uma explicação com:

- Indicador de equilíbrio.
- Desvio médio das competências.
- Número de competências comparadas.
- Cobertura dos dados disponíveis.

Exemplo ilustrativo:

Equilibrio: 93.33/100. Desvio medio: 6.67 pontos.
Competencias comparadas: 3/3. Cobertura dos dados: 100.00%.

Quando não existem dados conhecidos, é apresentada
uma explicação sobre a impossibilidade de calcular
o indicador.

## 10. Integração com a persistência

O método público disponibilizado pelo MatchingService é:

List<PlannedGroup> planGroups(List<String> studentNumbers)

Cada PlannedGroup contém:

- Lista de números dos estudantes.
- Indicador de equilíbrio.
- Explicação automática.

O resultado pode ser recebido pelo GroupGenerationService
para persistência das gerações, grupos e respetivos membros.

Metadados propostos para a integração:

- algorithmVersion: 1.0
- strategy: BALANCED_COMPETENCIES

O algoritmo não é responsável pela persistência direta
dos resultados nem pelo controlo de permissões.

## 11. Testes automatizados

Foram desenvolvidas as seguintes classes de teste:

| Classe | Objetivo |
|---|---|
| GroupSizeCalculatorTest | Tamanhos válidos e impossíveis |
| MatchingProfileReaderTest | Validação e tratamento dos perfis |
| MatchingServiceTest | Distribuição e equilíbrio das competências |
| GroupBalanceCalculatorTest | Indicadores e explicações |
| MatchingPersistenceIntegrationTest | Integração com os serviços e H2 |

Os testes abrangem:

- Distribuições de 4, 5, 8, 9, 10 e 23 estudantes.
- Distribuições impossíveis.
- Estudantes duplicados.
- Estudantes sem competências conhecidas.
- Competências complementares.
- Reprodutibilidade dos resultados.
- Influência das competências na distribuição.
- Persistência dos grupos.
- Preservação das gerações anteriores.

A execução completa dos testes é realizada com:

mvn clean test

Os resultados finais e as métricas de cobertura
serão documentados no âmbito da Issue #29.

## 12. Limitações

- O algoritmo utiliza uma heurística e não garante
  uma solução matematicamente ótima.
- Os resultados dependem da qualidade dos dados disponíveis.
- O Cold Start é baseado na autoavaliação dos estudantes.
- A ocupação dos grupos e a ordem de processamento
  podem influenciar o resultado final.
- O indicador de equilíbrio não mede diretamente
  a produtividade ou o sucesso académico.
- A consulta individual dos perfis pode apresentar
  limitações de desempenho em contextos muito grandes.
- Os indicadores e explicações são preservados nas gerações,
  mas não constituem um snapshot completo dos perfis originais.

## 13. Melhorias futuras

- Permitir pesos diferentes por competência.
- Diferenciar o peso das notas académicas e do Cold Start.
- Otimizar a consulta dos perfis na base de dados.
- Avaliar trocas de estudantes entre grupos após
  a distribuição inicial.
- Permitir estratégias alternativas de matching.
- Guardar snapshots completos das competências utilizadas.

## 14. Conclusão

A implementação procura garantir a distribuição completa
dos estudantes em grupos válidos, utilizando as
competências disponíveis para promover o equilíbrio.

A separação entre matching e persistência permite
integrar o algoritmo com a API do StudyMatch e facilita
os testes, a manutenção e a evolução do sistema.

Issue: #26
Sprint: 3
Versão do algoritmo: 1.0
