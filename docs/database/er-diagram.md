# Diagrama ER (T063)

Derivado das migrations Flyway `V1`–`V4` em `src/main/resources/db/migration/`.

```mermaid
erDiagram
    customers ||--o{ vehicles : possui
    customers ||--o{ service_orders : solicita
    vehicles ||--o{ service_orders : "atendido em"
    service_orders ||--o{ service_order_items : contem
    service_orders ||--o{ quotations : "versoes de orcamento"
    quotations ||--o{ quotation_lines : detalha
    quotations ||--o| approvals : "decidido por"
    service_orders ||--o{ service_order_status_history : registra
    service_order_status_history ||--o| status_notifications : "gera (outbox)"
    service_orders ||--o{ status_notifications : notifica
    service_orders ||--o{ external_decision_receipts : "recibos de decisao"
    inventory_items ||--o{ inventory_movements : movimenta
    service_orders |o--o{ inventory_movements : consome
    service_order_items |o--o{ inventory_movements : origina
    administrators ||--o{ inventory_movements : "executa"
    administrators ||--o{ administrator_roles : possui

    customers { uuid id PK
        varchar document_type
        varchar document_value UK
        varchar name
        varchar email
        boolean active }
    vehicles { uuid id PK
        uuid customer_id FK
        varchar license_plate UK
        int production_year
        boolean active }
    service_orders { uuid id PK
        uuid customer_id FK
        uuid vehicle_id FK
        varchar status
        varchar tracking_token_hash UK }
    service_order_items { uuid id PK
        uuid service_order_id FK
        varchar source_type
        numeric unit_price_snapshot
        bigint consumed_quantity }
    quotations { uuid id PK
        uuid service_order_id FK
        int version_number
        varchar state
        numeric total }
    quotation_lines { uuid id PK
        uuid quotation_id FK
        numeric line_total }
    approvals { uuid id PK
        uuid quotation_id FK, UK
        varchar decision }
    service_order_status_history { uuid id PK
        uuid service_order_id FK
        varchar to_status
        timestamptz occurred_at }
    status_notifications { uuid id PK
        uuid history_id FK, UK
        varchar state
        int attempts }
    external_decision_receipts { varchar event_id PK
        uuid service_order_id FK
        char payload_hash }
    catalog_services { uuid id PK
        varchar name
        numeric current_price }
    inventory_items { uuid id PK
        varchar item_type
        bigint available_quantity }
    inventory_movements { uuid id PK
        uuid inventory_item_id FK
        uuid actor_id FK
        varchar movement_type }
    administrators { uuid id PK
        varchar username UK }
    administrator_roles { uuid administrator_id FK
        varchar role }
```

`catalog_services` não tem FK de entrada: itens de OS e linhas de orçamento guardam `source_type`/`source_id` mais um
snapshot de descrição e preço, de propósito (ver `relational-model.md`).
