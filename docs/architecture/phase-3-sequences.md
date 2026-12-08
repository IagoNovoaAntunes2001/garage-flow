# Diagramas de sequência — fase 3 (T060)

## Autenticação por CPF

```mermaid
sequenceDiagram
    actor C as Cliente
    participant G as API Gateway
    participant L as Lambda auth
    participant S as Secrets Manager
    participant DB as RDS (readonly)
    C->>G: POST /api/v1/auth/customer/token {document}
    G->>L: invoca (rota publica, rate limited)
    L->>L: valida formato e digitos do CPF
    alt CPF invalido
        L-->>C: 401 generico (sem consultar banco)
    else CPF valido
        L->>S: credencial readonly e segredo JWT cliente
        L->>DB: SELECT id WHERE document = ? AND active
        alt inexistente ou inativo
            L-->>C: 401 generico (anti-enumeracao)
        else ativo
            L-->>C: 200 JWT (sub=UUID, roles=[CUSTOMER], exp curto)
        end
    end
```

## Abertura de OS e acesso protegido

```mermaid
sequenceDiagram
    actor A as Administrador
    participant G as API Gateway
    participant Z as Lambda authorizer
    participant P as garage-flow (EKS)
    participant DB as RDS
    participant Q as SQS FIFO
    participant N as Lambda notificacoes
    participant E as SES
    A->>G: POST /api/v1/service-orders (Bearer JWT ADMIN)
    G->>Z: valida assinatura, iss, aud, exp e papel da rota
    Z-->>G: allow
    G->>P: via VPC Link/NLB
    P->>P: defesa em profundidade (papel/dono)
    P->>DB: transacao: OS, snapshots, historico e outbox status_notifications
    P-->>A: 201 OS + token de tracking (uma vez)
    P->>Q: publica evento a partir do outbox
    Q->>N: entrega (retry, DLQ)
    N->>N: idempotencia (DynamoDB)
    N->>E: envia e-mail de status
```

Sem JWT valido, ou com papel insuficiente, o authorizer nega a rota no gateway (401/403) e a aplicação não é invocada.
Sequências de domínio adicionais (aprovação, tracking): `sequences.md`.
