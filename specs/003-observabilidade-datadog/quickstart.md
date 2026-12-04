# Guia de validação: Observabilidade Datadog da fase 3

**Data**: 2026-12-03
**Escopo**: validar a implementação da feature sem expor segredos e sem alterar AWS/Datadog sem autorização.

## 1. Pré-requisitos

- Docker, Java 17 e Gradle wrapper do repositório.
- Acesso ao cluster/AWS somente se a validação em nuvem tiver sido autorizada.
- Conta Datadog autorizada, site/região definidos e chaves fornecidas por gerenciador de segredos ou variáveis de ambiente.
- Nenhuma chave Datadog, JWT, senha ou credencial AWS deve ser escrita no repositório.

## 2. Validação local sem credenciais Datadog

1. Executar testes automatizados:

   ```sh
   ./gradlew clean test
   ./gradlew build koverVerify
   ```

2. Subir a aplicação local:

   ```sh
   cp .env.example .env
   docker compose up --build
   ```

3. Emitir uma requisição de validação com correlação controlada:

   ```sh
   curl -i -X POST \
     -H 'Content-Type: application/json' \
     -H 'X-Correlation-ID: obs-local-001' \
     -d '{}' \
     http://localhost:8080/api/v1/auth/token
   ```

   Resultado esperado: mesmo que a credencial seja inválida/ausente, a resposta contém `X-Correlation-ID: obs-local-001`; o log do container é JSON e contém o mesmo `correlationId`. O corpo da requisição de teste não deve conter senha real.

4. Verificar métricas no canal interno de management definido pela implementação. O caminho esperado é `/actuator/prometheus` na porta de management configurada. Resultado esperado: endpoint não exige credencial Datadog, não expõe detalhes sensíveis e não fica acessível pela rota pública do API Gateway.

5. Executar um fluxo controlado de criação/transição de OS usando os cenários já existentes do projeto. Resultado esperado: métricas customizadas de criação/transição aparecem no endpoint Prometheus e logs não contêm documento completo, token ou senha.

6. Simular exportação indisponível ou desabilitada conforme configuração implementada. Resultado esperado: fluxo de negócio continua funcionando.

## 3. Validação Kubernetes/Datadog autorizada

Executar somente após autorização do responsável e confirmação da conta/organização.

1. Conferir que `service`, `env` e `version` estão corretos nos manifests/valores. Nunca usar `latest` para a biblioteca Java.
2. Instalar/atualizar o Datadog Agent conforme `k8s/datadog/` e credenciais externas documentadas.
3. Fazer rollout da aplicação em ambiente de homologação/demonstração e aguardar readiness.
4. Gerar tráfego controlado com identificadores `obs-validation-*`:
   - consulta de health;
   - autenticação administrativa de teste;
   - criação de cliente/veículo/OS com dados fictícios;
   - transição de status e, quando aplicável, decisão externa.
5. Confirmar no Datadog:
   - métricas de Kubernetes por workload;
   - métricas HTTP/JVM/customizadas;
   - logs JSON com `correlationId`;
   - traces com o mesmo serviço/ambiente/versão;
   - dashboards `Garage Flow — Operação` e `Garage Flow — Ordens de serviço` atualizados em até cinco minutos.
6. Verificar no Metrics Catalog se as distribuições `garage_flow.http_server_requests_seconds` e `garage_flow.service_order_status_duration_seconds` possuem “percentile aggregations” habilitadas. Se a ativação for necessária, ela é uma alteração externa da conta e só pode ocorrer com autorização explícita registrada; sem esse passo, consultas/monitores p50/p95 não devem ser considerados validados.
7. Provocar falha controlada de notificação/integração previamente combinada. Resultado esperado: métrica de erro aumenta e alerta correspondente dispara dentro do limite definido.
8. Restaurar a condição normal e confirmar recuperação do alerta.
9. Revisar pelo menos 50 logs/traces da validação procurando senhas, tokens, segredos, documentos completos e payloads pessoais.
10. Registrar evidências sem segredos em `docs/operations/` ou `docs/submission/`, incluindo horário, ambiente, versão, consultas usadas, resultados, pendências e limitações de amostragem.

## 4. Critérios de falha da validação

Interromper e corrigir antes de aceitar a feature se ocorrer qualquer item abaixo:

- endpoint de métricas acessível publicamente pelo API Gateway;
- logs ou traces com segredo, token, documento completo ou payload pessoal;
- fluxo de negócio falhar quando a exportação de telemetria estiver indisponível;
- métricas customizadas usarem IDs de OS/correlação como label;
- dashboards não separarem ambiente ou misturarem teste com produção;
- alerta obrigatório não disparar na falha controlada;
- instalação cluster-wide executada sem autorização registrada.

## 5. Desativação segura

Antes de remover qualquer recurso, registrar o que deve ser preservado e obter autorização. Não remover dados históricos, conta Datadog, integração AWS, segredos ou recursos compartilhados por padrão. A documentação deve indicar como desligar coleta/instrumentação sem afetar o fluxo de negócio.
