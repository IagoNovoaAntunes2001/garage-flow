# Convivencia dos tokens de OS com JWT CUSTOMER (T025)

**Estado em 2026-12-04:** decisao de compatibilidade local; nenhuma mudanca de
acesso no gateway ou validacao em homologacao foi executada.

## Contrato atual e decisao

O JWT CUSTOMER identifica o cliente (`sub` UUID) para consultar **somente as
proprias OS** nas novas rotas. O token opaco `X-Service-Order-Token` e uma
capability de uma OS especifica, nao uma credencial de cliente nem de ADMIN.
Hoje o token e entregue uma unica vez na resposta do `POST
/api/v1/admin/service-orders`, e seu hash e armazenado na OS. O mesmo token
autoriza acompanhamento e aprovacao/rejeicao da cotacao; nao existe token
separado de aprovacao.

| Rota | Barreira atual | Politica durante a convivencia |
| --- | --- | --- |
| `POST /api/v1/admin/service-orders` | JWT ADMIN | Continua ADMIN; retorna token opaco para a OS criada. |
| `GET /api/v1/customer/service-orders[/{id}]` | JWT CUSTOMER | Somente dono identificado pelo `sub`; acesso cruzado responde 404. Token opaco nao substitui JWT. |
| `GET /api/v1/tracking/service-orders/{id}` | Token opaco da OS | Preservar acesso por link ate expiracao/revogacao, sem exigir JWT retroativamente. |
| `POST /api/v1/customer-approvals/{id}/approve` e `/reject` | Token opaco da OS | Preservar posse do link ate expiracao/revogacao, sem exigir JWT retroativamente. |
| `/api/v1/admin/**` | JWT ADMIN | Nunca aceitar JWT CUSTOMER nem token opaco. |

Nas rotas legadas o gateway nao deve interceptar `X-Service-Order-Token` nem
aplicar o authorizer JWT: a aplicacao continua verificando o hash associado ao
ID da OS, expiracao e revogacao. Para as novas rotas CUSTOMER, o gateway deve
exigir JWT CUSTOMER por rota e a aplicacao deve repetir a validacao por dono.
O endpoint de login CPF e publico, sem JWT previo.

## Ciclo de vida, revogacao e limites

- JWT CUSTOMER: HS256 com segredo distinto do ADMIN, issuer/audience dedicados,
  `roles=["CUSTOMER"]`, `sub` UUID e TTL padrao de 900 segundos. Sem refresh
  token nem denylist; expiracao ou rotacao do segredo encerram a sessao (rotacao
  afeta todos os tokens assinados por ele). Desativar o cadastro nao revoga
  automaticamente tokens ja emitidos; para bloqueio imediato seria necessario
  validar status em cada requisicao ou manter denylist.
- Token opaco: prazo de 30 dias desde a criacao da OS; hash no banco, revogavel
  por `tracking_revoked_at`. A mesma revogacao bloqueia tracking e aprovacao.
  Sem reemissao automatica e sem renovacao via JWT. Acesso por link nao implica
  verificacao da identidade do portador: um link vazado pode ser usado ate a
  expiracao/revogacao. Nao incluir token em URL/query, logs ou traces; transmitir
  pelo header, por HTTPS.
- CPF sozinho e um identificador fraco como prova de identidade: JWT nao deve
  ser tratado como segundo fator independente do link. Se ambos forem exigidos
  em uma rota futura, verificar **tambem** que `sub` e dono da OS; a prova de
  posse do link continua necessaria para aprovacao, nao apenas JWT.

## Criterio de migracao (nao implementado)

1. Manter rotas legadas disponiveis e testadas enquanto houver links validos;
   nao mudar `permitAll` para exigir JWT sem um fluxo de reemissao/aviso.
2. Para novas jornadas, preferir consulta por JWT CUSTOMER nas rotas de dono.
   Aprovacao segue exigindo token opaco; eventual rota de aprovacao com JWT +
   token exige implementacao e testes separados, sem ampliar a rota legada.
3. Somente apos comunicar os titulares e deixar vencer/revogar **o ultimo**
   token emitido (incluindo novas OS, que ainda recebem token), decidir
   desativacao ou autenticacao obrigatoria por rota com evidencias de uso,
   janela de rollback e checkpoint explicito. Nao ha data de corte automatica.
4. Validar em homologacao: links anteriores e novos, expiracao/revogacao,
   acesso cruzado, regressao ADMIN e ausencia de token/CPF nos logs. A
   publicacao no gateway depende de T022/T027 e de aprovacao separada.
