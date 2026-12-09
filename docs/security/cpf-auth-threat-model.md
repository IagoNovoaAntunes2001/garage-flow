# Threat model e privacy review — autenticação de cliente por CPF

**Data**: 2026-12-03
**Status**: atualizado parcialmente com evidências locais T014–T026 e evidências de homologação de 2026-12-06; T028 final continua aberta para decisão formal de rate limit por IP/enumeração, métricas/observabilidade de autenticação e documentação de riscos residuais
**Escopo**: fluxo de autenticação de cliente por CPF via function serverless, emissão/validação de JWT CUSTOMER, autorização por dono e tratamento de CPF em JWT, logs, métricas e banco.

## 1. Descrição do fluxo analisado

```text
cliente → API Gateway (rota pública /auth/customer/token)
        → function de autenticação (valida formato/dígitos do CPF)
        → RDS PostgreSQL (consulta read-only: cliente existe? ativo?)
        → function emite JWT CUSTOMER (sub = UUID técnico, roles=[CUSTOMER], expiração curta)
cliente → API Gateway + Lambda authorizer (valida JWT nas rotas protegidas)
        → aplicação (defesa em profundidade: autorização por dono)
```

Decisões confirmadas em 2026-12-03 incorporadas aqui: arquitetura API Gateway + Lambda authorizer; function serverless emite o JWT; CPF não deve aparecer completo em token, logs ou métricas.

## 2. Ativos e dados classificados

| Ativo | Classificação | Onde existe hoje | Regra da fase 3 |
| --- | --- | --- | --- |
| CPF completo (11 dígitos) | dado pessoal sensível (LGPD) | coluna `customers.document_value` (VARCHAR(14), plaintext) | permanece restrito ao banco; nunca em JWT/log/métrica/trace; avaliação de minimização no banco na seção 7 |
| UUID técnico do cliente | identificador técnico | `customers.id` | `sub` do JWT CUSTOMER |
| Segredo de assinatura JWT | segredo crítico | Secrets Manager `garage-flow/jwt` | segredo separado para CUSTOMER recomendado (`garage-flow/jwt-customer`); rotação documentada |
| Credencial read-only do banco | segredo crítico | Secrets Manager `garage-flow/homologacao/database-readonly` (valor bootstrap fora do state) | somente SELECT nas colunas/tabelas necessárias; negação de escrita comprovada |
| Token JWT emitido | credencial de sessão | tráfego cliente→gateway | TTL curto; nunca registrado em log; não persistido |
| E-mail de notificação | dado pessoal | `customers.email`, outbox | fora do escopo do login; regras de notificação no fluxo T075–T081 |

## 3. Ameaças e contramedidas (STRIDE adaptado)

### T1 — Enumeração de CPFs válidos (information disclosure)

**Ameaça**: atacante testa CPFs em massa no endpoint público e infere, pelas respostas, quais CPFs são clientes ativos — vazamento de dados pessoais e alvo para abuso posterior.

**Contramedidas obrigatórias**:
- resposta `401` com mesmo status e corpo para CPF inválido, inexistente e inativo; uniformidade de tempo e headers na borda ainda precisa ser medida;
- rate limiting no API Gateway para a rota de login (limite baixo por IP, ex.: 5 req/min — valor final no RFC-002) e/ou throttling na function;
- alerta operacional sobre volume anômalo de falhas de autenticação (métrica de contagem **sem** o CPF);
- CAPTCHA/WAF ficam como endurecimento futuro documentado, fora do MVP acadêmico — registrar como risco aceito ou melhoria.

**Residual**: médio. Rate limit reduz, mas não elimina enumeração distribuída. Aceito para o contexto acadêmico com monitoramento, a menos que o responsável exija WAF/CAPTCHA.

### T2 — Credential stuffing / brute force de CPF

**Ameaça**: como o "segredo" é apenas o CPF (fator conhecimento fraco), um atacante que conhece o CPF da vítima (dado frequentemente vazado) autentica-se como ela.

**Análise honesta**: CPF sozinho **não é autenticação forte** — é o modelo exigido pelo enunciado. Mitigações possíveis dentro do escopo:
- expiração curta do token (minutos) limitando a janela de abuso;
- autorização por dono restrita ao próprio cliente, impedindo pivô lateral;
- monitoramento de emissões de token por cliente (agregado, sem CPF) para detectar abuso;
- documentar explicitamente na entrega que CPF é identificador, não segredo, e que produção real exigiria fator adicional (OTP, magic link por e-mail — candidato natural dado o fluxo de notificações serverless).

**Residual**: alto para impersonação dirigida com CPF conhecido; mitigado parcialmente. **Risco deve ser declarado no vídeo/PDF e na documentação final.**

### T3 — Vazamento de CPF em logs, métricas e traces (information disclosure)

**Ameaça**: CPF completo aparece em logs da function, logs HTTP, métricas, traces ou mensagens de erro.

**Contramedidas obrigatórias**:
- function registra no máximo identificador técnico da tentativa e resultado classificado (`invalid_format`, `not_found`, `inactive`, `issued`) — nunca o CPF nem seu hash reversível simples;
- se correlação for indispensável, usar HMAC truncado (ex.: 8 hex de HMAC-SHA256 com chave em Secrets Manager) — decisão final no RFC-002;
- métricas de autenticação usam somente dimensões controladas: `result` (enum acima) — cardinalidade baixa, sem documento;
- rota sanitizada no log HTTP já existe (`CorrelationIdFilter`); garantir que o corpo da requisição nunca seja logado;
- validação automática: revisão de amostra de logs na homologação (SC-005 da spec 003) e teste automatizado na suíte da function.

### T4 — Tokens com excesso de dados ou vida longa (spoofing/tampering)

**Contramedidas obrigatórias**:
- `sub` = UUID técnico do cliente — **nunca** o CPF;
- claims mínimos: `iss` dedicado de cliente, `aud`, `sub`, `roles=[CUSTOMER]`, `iat/nbf/exp`; TTL curto (proposta: 15 minutos, alinhado ao ADMIN atual — confirmar no RFC-002);
- sem refresh token no MVP: nova autenticação exige novo POST;
- segredo de assinatura CUSTOMER separado do ADMIN (recomendação) — compromise de um não derruba o outro;
- revogação: não há lista de revogação no MVP; a mitigação é o TTL curto — limitação declarada.

### T5 — Autorização quebrada por dono / IDOR (elevation of privilege)

**Ameaça**: cliente com token válido acessa OS/dados de outro cliente manipulando IDs na URL.

**Contramedidas obrigatórias**:
- authorizer do gateway valida papel CUSTOMER apenas como primeira barreira;
- aplicação impõe autorização por dono: recursos de cliente são filtrados/verificados pelo `sub` do token (T024), com testes de acesso cruzado negado (T026);
- tokens de tracking/aprovação legados convivem durante a migração (T025) sem afrouxar a regra de dono para rotas novas;
- resposta de acesso indevido indistinguível de recurso inexistente (`404`/mesma forma), evitando enumeração de OS.

### T6 — Comprometimento da credencial read-only ou da function (tampering/DoS)

**Contramedidas obrigatórias**:
- credencial read-only com `SELECT` restrito às colunas necessárias (`id`, `document_value`, `active` — modelo final no RFC-002) e revogável;
- function em VPC privada quando necessário para alcançar o RDS, com security group mínimo egress→RDS somente (T045);
- timeout/memória concorrencia limitados na function; reserved concurrency baixa como circuit breaker de custo/abuso;
- logs da function com retenção controlada e sem CPF; alarmes de erro/duração via observabilidade da spec 003;
- secrets lidos em runtime do Secrets Manager, nunca em variáveis de ambiente plaintext nem no state/repositório.

### T7 — Interceptação em trânsito

- cliente→gateway: HTTPS obrigatório (já existente);
- gateway→NLB→aplicação: HTTP interno hoje (risco herdado da fase 2, registrado no baseline) — token e CPF trafegam nesse trecho; TLS interno é melhoria recomendada a registrar no RFC-001/RFC-002 com custo/complexidade;
- function→RDS: tráfego em VPC privada com TLS verificado por CA RDS obrigatório (`rds.force_ssl=1`); conexão real com verificação de certificado/hostname comprovada em homologação.

### T8 — Abuso de custo / negação de serviço (DoS/cost)

- rate limit no gateway na rota pública; throttling da function;
- alarmes de invocações anômalas da function e de erros 4xx/5xx no gateway (spec 003);
- ausência de cache de authorizer já existente por segurança — revisitar somente com análise de custo×segurança.

## 4. Minimização de CPF por superfície

| Superfície | Regra |
| --- | --- |
| JWT | proibido CPF completo; `sub` é UUID técnico |
| Logs de aplicação/function/gateway | proibido; somente resultado classificado e IDs técnicos |
| Métricas | proibido como label/dimensão; somente enums controlados |
| Traces | proibido como atributo; header `x-correlation-id` permitido, demais headers não |
| Respostas de erro | não diferenciar inválido/inexistente/inativo |
| Banco | ver seção 7 — avaliação de minimização/criptografia |

## 5. Anti-enumeração: requisitos de implementação

1. mesma resposta para os três fracassos (status, corpo, headers; tempo de resposta sem vazamento significativo — a consulta ao banco pode ser executada mesmo para CPF de formato válido inexistente para uniformizar timing, ou aceita a diferença declarada);
2. formato inválido pode falhar rápido **sem** consulta (não vaza existência, apenas formato — informação pública do algoritmo de CPF);
3. logs internos podem diferenciar os motivos para diagnóstico, mas sem o CPF;
4. nunca retornar se o cliente está inativo vs. inexistente.

## 6. Compatibilidade com tokens de tracking/aprovação existentes

A matriz de acesso, janela de convivencia e criterio de desativacao estao em
[`customer-token-migration.md`](customer-token-migration.md). O token opaco de
30 dias protege as rotas legadas de tracking **e** aprovacao: nao existe token
de aprovacao separado. Links ja emitidos continuam validos ate expirar ou
serem revogados; nao passam a exigir JWT retroativamente. O JWT CUSTOMER
protege apenas as novas rotas de consulta por dono. Nao se considera JWT
baseado apenas em CPF um segundo fator independente.

## 6.1 Evidencia local e lacunas para T028

- Function: validacao estrita de CPF antes de dependencias externas; consulta
  parametrizada read-only retorna apenas `id`/`active`; rejeicao generica e
  JWT HS256 com `iss=garage-flow-customer`, `aud=garage-flow-api`, `sub` UUID,
  `roles=["CUSTOMER"]` e TTL padrao 900s. Testes unitarios locais T020.
- Aplicacao: decoder separa ADMIN de CUSTOMER e falha fechado sem segredo
  CUSTOMER; consultas filtram por dono, retornam 404 em acesso cruzado.
  Testes de integracao locais T026 cobrem tokens invalidos/expirados e ADMIN.
- Na evidência local inicial de 2026-12-03, estavam pendentes authorizer
  CUSTOMER, rede privada/SSL, leitura real dos segredos, IAM read-only, rate
  limit por rota e logs no gateway. Rotação/revogação imediata de JWT
  individual continuam inexistentes; o estado `active` só é consultado na
  emissão, portanto desativação não invalida JWT já emitido.

**Atualizacao local posterior (2026-12-04):** o novo authorizer ADMIN/CUSTOMER
por `routeKey` fica em `garage-flow-auth-lambda`, com role e logs separados.
O state de plataforma prepara rotas protegidas explicitamente e login
`authorization_type=NONE`; `$default` so e criado na segunda passagem,
preservando os links opacos na aplicacao. Throttle do stage para login
(1 req/s, burst 2) e **global por rota**, nao e limite por IP nem defesa
suficiente contra enumeração distribuida. Um controle por IP ou aceite
formal deste risco permanecia pendente naquela data. Access logs
do gateway contêm apenas IDs/rota/status/latencia, sem corpo ou headers.

**Atualização de homologação (2026-12-06):** authorizer route-scoped
ADMIN/CUSTOMER, login público, segredos CUSTOMER/readonly, rede privada,
leitura do Secrets Manager por endpoint privado, TLS RDS verificado por CA e
credencial read-only com SELECT restrito/negação de escrita foram exercidos
em AWS real. O fluxo principal com JWT CUSTOMER sem CPF, isolamento por dono
e acesso cruzado 404 foi validado com massa sintética. Varredura sanitizada
recente dos logs da aplicação não encontrou CPF completo, JWT, senha ou
secret; validação cruzada sistemática de logs de Lambda/authorizer/API Gateway
e métricas controladas ainda precisa ser registrada. O throttle existente é
global por rota, não por IP; a decisão formal de WAF/rate limit por IP ou
aceite do risco de enumeração distribuída continua pendente. T028 continua aberta.

## 7. Avaliação de minimização do CPF no banco

**Estado atual**: `customers.document_value` armazena os 11 dígitos em plaintext; a consulta de clientes por documento é funcionalidade de negócio (cadastro/busca administrativa), não só de login.

**Opções analisadas**:

| Opção | Prós | Contras | Veredito |
| --- | --- | --- | --- |
| manter plaintext + controles de acesso | simples; busca direta; compatível com o existente | dado legível por qualquer credencial com SELECT | aceitável no contexto acadêmico **se** credencial da function for read-only restrita e acesso operacional for controlado — documentar risco |
| coluna adicional com hash keyed (HMAC) para lookup + valor criptografado | reduz exposição em vazamento de leitura | exige migração de dados, rotação de chave, mudanças na aplicação; fora do prazo | recomendado como evolução; registrar em RFC futuro se exigido por avaliação |
| criptografia de coluna/pgcrypto | proteção em repouso além do storage encryption | complexidade operacional e chave extra | fora do MVP; RDS já tem `storage_encrypted=true` |

**Decisão de trabalho (a confirmar no RFC-002)**: manter plaintext com controles — credencial read-only restrita para a function, storage encryption ativo, nenhuma exposição em logs/telemetria — e declarar a evolução de minimização como melhoria futura. LGPD: finalidade legítima de autenticação do titular; retenção conforme política de dados cadastrais existente.

## 8. Checklist de verificação antes do aceite (alimenta T028)

- [x] testes locais: resposta generica para invalido/inexistente/inativo (timing/headers de borda pendentes);
- [ ] teste de ausência de CPF em logs da function e da aplicação durante login e uso de rotas;
- [x] teste local de acesso cruzado entre clientes negado (T026);
- [x] inspecao local do JWT emitido: sem CPF, TTL curto, issuer/audience corretos;
- [ ] métricas de autenticação somente com dimensões controladas;
- [ ] rate limit configurado e demonstrado no gateway;
- [x] credencial read-only com escopo mínimo verificado (SELECT restrito e negação de escrita comprovados em homologação);
- [ ] TLS/segredos/observabilidade revisados contra este documento;
- [ ] seção de riscos residuais copiada para a documentação de entrega.

## 9. Decisões finais e riscos residuais (T028)

Estado implementado em 2026-12-08, consolidado a partir das seções anteriores e do código das functions.

| Tema | Decisão implementada | Limitação declarada |
| --- | --- | --- |
| Claims | `iss`/`aud` próprios de cliente, `sub` = UUID técnico, `roles=[CUSTOMER]`, `iat/nbf/exp`; sem CPF nem dados pessoais | HS256 exige segredo compartilhado entre emissor e validadores; segredo separado do ADMIN |
| Expiração | TTL padrão de 900 s, aceito entre 60 e 3600 s; sem refresh token | nova autenticação exige novo POST |
| Revogação | não há lista de revogação; a mitigação é o TTL curto | token roubado vale até expirar; rotação do segredo invalida todos os tokens |
| Enumeração | 401 idêntico para CPF inválido, inexistente e inativo; CPF inválido não consulta o banco | timing e headers de borda não foram medidos |
| Rate limit | throttle na rota pública de login no stage (taxa 1 req/s, burst 2) e concorrência reservada baixa na Lambda | o throttle é por rota, não por IP; um atacante distribuído ou um único cliente abusivo consome a cota de todos |
| Privacidade | CPF fora de JWT, logs e métricas; login com credencial somente leitura restrita às colunas necessárias | `document_value` fica em texto no banco (storage cifrado), seção 7 |
| Trânsito | HTTPS até o gateway e TLS verificado até o RDS | gateway para NLB e aplicação usa HTTP interno |

**Riscos residuais a aceitar ou tratar:**

1. **Impersonação com CPF conhecido (alto):** o CPF é identificador, não segredo. Produção real exigiria segundo fator (OTP ou link por e-mail).
2. **Enumeração distribuída e negação de serviço por cota (médio):** exige WAF/rate limit por IP, que não foi implementado (T046).
3. **Sem revogação individual de token (médio):** aceito pelo TTL curto.
4. **HTTP interno entre NLB e aplicação (baixo/médio):** TLS interno fica como melhoria.

Estes riscos devem ser citados no vídeo e no PDF de entrega. Os itens do checklist da seção 8 que dependem de AWS (rate limit demonstrado, ausência de CPF em logs reais, métricas) seguem para validação em T044/T046.
