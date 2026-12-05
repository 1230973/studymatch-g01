# StudyMatch — Análise de segurança OWASP ZAP e teste manual (Issue #31)

## 1. Objetivo

Executar uma análise automatizada à aplicação e à API, interpretar os alertas relevantes e confirmar manualmente que o backend aplica as regras de autorização, titularidade, CSRF e sessão.

## 2. Ambiente

| Item | Valor |
|---|---|
| Data | 05/12/2026 |
| Branch / commit base | `integration/25-group-formation` (PR #38), `0889112` |
| Ferramenta | OWASP ZAP 2.16.0, modo comando (`-cmd -quickurl`): spider tradicional + scan passivo + scan ativo com política por omissão |
| Alvos | Frontend `http://127.0.0.1:5173/` (servidor de desenvolvimento Vite); API `http://127.0.0.1:8080/api/health` e `http://127.0.0.1:8080/api/auth/csrf` |
| Backend | Spring Boot 3.5.16, perfil `demo`, PostgreSQL 17.2 local |

Limitação importante: o scan ZAP foi **não autenticado**. Os endpoints protegidos devolvem 401 ao ZAP, por isso a autorização foi avaliada através do teste manual (secção 4) e dos testes JUnit existentes (`CsrfSecurityApiTest`, `MyGroupsApiTest`, `StudentCredentialSecurityApiTest`).

## 3. Resultados OWASP ZAP

Não foram reportados alertas de risco **High**. Não foram detetadas injeções (SQL, XSS, path traversal, etc.) pelo scan ativo.

| # | Alerta | Risco (confiança) | Onde | Impacto | Necessita correção? |
|---|---|---|---|---|---|
| Z1 | Content Security Policy (CSP) Header Not Set | Medium (High) | Frontend: `/`, `/robots.txt`, `/sitemap.xml` | Sem CSP, um eventual XSS teria menos barreiras a carregar scripts externos. | **Sim, em produção.** O alvo é o servidor de desenvolvimento Vite, que não define cabeçalhos de segurança. Recomenda-se servir o build (`frontend/dist`) num servidor/proxy que envie `Content-Security-Policy` (p. ex. `default-src 'self'; connect-src 'self' <api>`). |
| Z2 | Hidden File Found (`/.hg`, `/.bzr`, `/._darcs`, `/BitKeeper`) | Medium (Low) | Frontend | Possível exposição de metadados de controlo de versões. | **Não — falso positivo.** O Vite devolve `index.html` com 200 para qualquer caminho (fallback de SPA); esses diretórios não existem no projeto. Em produção, o servidor deve devolver 404 para caminhos de ficheiros inexistentes. |
| Z3 | Cookie without SameSite Attribute | Low (Medium) | API: `Set-Cookie: JSESSIONID` | O cookie de sessão pode ser enviado em pedidos cross-site, facilitando CSRF. | **Mitigado, melhoria recomendada.** Os pedidos de escrita exigem token CSRF de sessão (confirmado no teste TM-04). Recomenda-se ainda configurar `server.servlet.session.cookie.same-site=lax` (e `secure=true` com HTTPS) como defesa em profundidade. Não foi alterado nesta entrega para não interferir com a configuração já validada do PR #38. |
| Z4 | X-Content-Type-Options Header Missing | Low (Medium) | Frontend (Vite dev) | Navegadores antigos podem fazer MIME-sniffing. | **Apenas no frontend de desenvolvimento.** A API Spring Security já envia `X-Content-Type-Options: nosniff` (confirmado nos cabeçalhos das respostas). Configurar no servidor de produção do frontend. |
| Z5 | Information Disclosure — Suspicious Comments | Informational | Frontend (`@vite/client`, `main.jsx`) | Palavras como `from`, `debug`, `query` no código JavaScript. | **Não.** São imports ES e código do cliente HMR do Vite, não comentários com informação sensível. Não aparecem no build de produção. |
| Z6 | Modern Web Application | Informational | Frontend | Informativo: SPA React. | Não. |
| Z7 | User Agent Fuzzer | Informational | API | O ZAP testou vários `User-Agent`; respostas consistentes. | Não. |

Resumo por risco: High 0 · Medium 2 (1 real em ambiente de desenvolvimento, 1 falso positivo) · Low 2 · Informational 3.

Observação: a API já devolve `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff`, `Cache-Control: no-store` e `X-XSS-Protection: 0` (cabeçalhos por omissão do Spring Security).

## 4. Teste manual de segurança à API

Executado com pedidos HTTP diretos (PowerShell `Invoke-WebRequest`) contra o backend real, com contas demo cujas palavras-passe foram geradas aleatoriamente para a sessão de teste e não foram guardadas. Nos testes de autorização em escrita foi sempre enviado um **token CSRF válido**, para garantir que o 403 resulta da regra de papel e não da falta de CSRF.

| ID | Cenário | Pedido | Esperado | Obtido | Resultado |
|---|---|---|---:|---:|---|
| TM-01 | Escalada vertical (escrita): aluno tenta operação de professor | `POST /api/grouping-contexts` como `2026001` (`ROLE_STUDENT`), com CSRF válido | 403 | 403 | Aprovado |
| TM-02 | Escalada vertical (leitura): aluno tenta listar todos os estudantes | `GET /api/students` como `2026001` | 403 | 403 | Aprovado |
| TM-03 | Controlo horizontal / IDOR: aluno muda o número na URL | `GET /api/students/2026002/profile` como `2026001` | 403 | 403 | Aprovado |
| TM-04 | CSRF: professor autenticado envia escrita sem token | `POST /api/grouping-contexts` como `professor`, sem `X-CSRF-TOKEN` | 403 | 403 | Aprovado |
| TM-05 | Acesso anónimo e reutilização de sessão após logout | `GET /api/grouping-contexts` sem sessão; depois `POST /api/auth/logout` e `GET /api/auth/me` com o cookie antigo | 401 / 401 | 401 / 401 | Aprovado |

5/5 aprovados. Os resultados brutos (sem cookies, tokens ou palavras-passe) estão em `docs/evidence/zap/manual-security-tests.json`.

### Exemplo detalhado — TM-01 (aluno tenta criar contexto)

1. `GET /api/auth/csrf` → 200, cookie `JSESSIONID` e token.
2. `POST /api/auth/login` com `{"username":"2026001","password":"<palavra-passe>"}` e cabeçalho `X-CSRF-TOKEN` → 200, `role: ROLE_STUDENT`.
3. `GET /api/auth/csrf` → novo token (a sessão é renovada no login).
4. `POST /api/grouping-contexts` com `{"name":"Contexto Tentativa Aluno"}`, cookie e `X-CSRF-TOKEN` válido → **403 Forbidden**.

Conclusão: a restrição `hasRole("TEACHER")` em `/api/grouping-contexts/**` é aplicada no backend, independentemente do que a interface React mostra.

## 5. Conclusões e recomendações

- Controlo de acessos por papel, titularidade, CSRF e ciclo de vida da sessão confirmados manualmente.
- O scan ZAP não encontrou vulnerabilidades de risco alto nem injeções.
- Recomendações para produção (não bloqueantes para a entrega académica):
  1. Definir `SameSite=Lax` e `Secure` no cookie de sessão e servir por HTTPS.
  2. Servir o frontend compilado com `Content-Security-Policy` e `X-Content-Type-Options: nosniff`, e devolver 404 a caminhos inexistentes.
  3. Repetir o scan ZAP em modo autenticado (contexto + utilizador) para cobrir os endpoints protegidos.
- A ausência de alertas não garante a ausência de vulnerabilidades.

## 6. Evidências

- `docs/evidence/zap/zap-frontend-report.json`
- `docs/evidence/zap/zap-api-health-report.json`
- `docs/evidence/zap/zap-api-csrf-report.json`
- `docs/evidence/zap/manual-security-tests.json`
