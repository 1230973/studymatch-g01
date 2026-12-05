# StudyMatch — Testes de desempenho JMeter (Issue #31)

## 1. Objetivo

Medir o comportamento da API REST integrada do Sprint 3 com carga baixa (Baseline) e com vários utilizadores virtuais em simultâneo (Load Test), sobre a mesma sequência de operações, e comparar os resultados.

## 2. Ambiente e condições

| Item | Valor |
|---|---|
| Data | 05/12/2026 |
| Branch / commit base | `integration/25-group-formation` (PR #38), `0889112` |
| Ferramenta | Apache JMeter 5.6.3 (modo não-GUI, `-n`) |
| Backend | Spring Boot 3.5.16, perfil `demo`, JAR empacotado, Java 17 (Corretto 17.0.10), `127.0.0.1:8080` |
| Base de dados | PostgreSQL 17.2 local (`127.0.0.1:5432`) |
| Máquina | Portátil de desenvolvimento Windows; JMeter, backend e PostgreSQL na mesma máquina |
| Autenticação | Sessão HTTP + CSRF ativo (`GET /api/auth/csrf` → `POST /api/auth/login` → novo `GET /api/auth/csrf`) |
| Dados | Contexto `JM31 - Ensaio de Carga Sprint 3` com 9 estudantes elegíveis fictícios (`2026001`, `2026002`, `JM31-03`…`JM31-09`), com mistura de histórico académico, Cold Start e perfil `UNKNOWN` |

Limitações: cliente e servidor partilham CPU e memória; não houve aquecimento separado da JVM; os resultados são indicativos de um ambiente local e não de produção.

## 3. Planos de teste

Ficheiros versionados em `jmeter/`:

- `StudyMatch-Baseline.jmx` — 1 utilizador virtual, 30 iterações.
- `StudyMatch-LoadTest.jmx` — 25 utilizadores virtuais, ramp-up 5 s, 10 iterações cada.

Fluxo por utilizador virtual:

1. `GET /api/auth/csrf` (uma vez)
2. `POST /api/auth/login` como professor (uma vez)
3. `GET /api/auth/csrf` pós-login (uma vez)
4. `GET /api/students` (por iteração)
5. `GET /api/students/2026001/profile` (por iteração)
6. `POST /api/grouping-contexts/{id}/generations` com `BALANCED_COMPETENCIES` — executa o matching e persiste a geração (por iteração)
7. `GET /api/grouping-contexts/{id}/generations/{genId}` (por iteração)

Cada pedido tem asserção sobre o código HTTP esperado (200 ou 201). Os planos **não contêm credenciais**: a palavra-passe é passada em tempo de execução com `-JteacherPassword`, e host, porta, contexto, threads e iterações são parametrizáveis.

### Execução

```powershell
jmeter -n -t jmeter/StudyMatch-Baseline.jmx -JteacherPassword=<palavra-passe local> -JcontextId=<id> -l baseline.jtl -e -o baseline-report
jmeter -n -t jmeter/StudyMatch-LoadTest.jmx -JteacherPassword=<palavra-passe local> -JcontextId=<id> -l loadtest.jtl -e -o loadtest-report
```

Parâmetros opcionais: `-Jhost`, `-Jport`, `-Jthreads`, `-Jrampup`, `-Jloops`. Não versionar os ficheiros `.jtl` nem os relatórios HTML completos, porque podem conter respostas da API.

## 4. Resultados

Valores retirados do relatório oficial do JMeter (`statistics.json`), guardado em `docs/evidence/jmeter/`.

### 4.1 Totais

| Métrica | Baseline (1 VU) | Load Test (25 VU) |
|---|---:|---:|
| Pedidos | 123 | 1075 |
| Tempo médio | 24,53 ms | 16,59 ms |
| Mediana | 11,00 ms | 6,00 ms |
| p90 | 65,60 ms | 44,00 ms |
| p95 | 86,60 ms | 50,20 ms |
| p99 | 155,72 ms | 113,48 ms |
| Mínimo / Máximo | 3 / 167 ms | 1 / 142 ms |
| Throughput | 38,85 req/s | 205,58 req/s |
| Taxa de erros | 0,00% | 0,00% |

### 4.2 Por operação

| Operação | Baseline média / p95 | Load média / p95 |
|---|---:|---:|
| `GET /api/students` | 6,10 / 12,80 ms | 3,50 / 5,00 ms |
| `GET /api/students/2026001/profile` | 10,10 / 23,75 ms | 5,75 / 8,00 ms |
| `POST /generations` (matching + persistência) | 65,67 / 135,65 ms | 41,76 / 56,00 ms |
| `GET /generations/{id}` | 12,40 / 21,15 ms | 8,10 / 11,00 ms |
| `POST /api/auth/login` (BCrypt) | 120 ms (1 amostra) | 114,40 / 140,50 ms |

## 5. Análise

- **Sem erros:** nenhuma das 1198 amostras falhou, incluindo os pedidos com CSRF e a geração concorrente de grupos no mesmo contexto. Todas as gerações devolveram 201.
- **Throughput:** passou de 38,85 para 205,58 req/s (≈5,3×) com 25 utilizadores, sem degradação de latência.
- **Latência não aumentou com a carga.** A média e o p95 do Load Test são inferiores aos do Baseline. A explicação mais provável é o aquecimento da JVM (JIT e pool de ligações): o Baseline foi a primeira execução após o arranque e inclui as primeiras gerações, mais lentas (máximo 167 ms). Não se deve concluir que a API é mais rápida com mais carga; conclui-se que, até 25 utilizadores concorrentes neste ambiente, não foi atingido nenhum ponto de saturação.
- **Operação mais pesada:** `POST /generations`, porque lê os perfis de competências dos 9 elegíveis, executa o matching e grava geração, grupos e membros numa transação. Mesmo assim, o p95 em carga ficou em 56 ms.
- **Login:** cerca de 110–140 ms, coerente com o custo intencional do BCrypt. Só acontece uma vez por sessão.

## 6. Limitações e trabalho futuro

- Ensaio local, com cliente e servidor na mesma máquina; números não são transferíveis para produção.
- Contexto com 9 elegíveis. O custo do matching cresce com o número de participantes; um ensaio com contextos de 50–200 estudantes seria o próximo passo.
- Não foi testado o limite de saturação (stress test) nem a duração prolongada (soak test).
- Cada iteração cria uma nova geração; a base de dados de teste acumulou 280 gerações no contexto de ensaio, o que é intencional (histórico preservado) mas deve ser tido em conta em consultas de histórico.

## 7. Evidências

- `jmeter/StudyMatch-Baseline.jmx`
- `jmeter/StudyMatch-LoadTest.jmx`
- `docs/evidence/jmeter/baseline-statistics.json`
- `docs/evidence/jmeter/loadtest-statistics.json`
