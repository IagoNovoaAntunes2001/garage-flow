# Especificação abrangente: Fase 3 corporativa do Garage Flow

**Criada**: 2026-12-03
**Estado**: Rascunho de programa validado contra enunciado oficial
**Fonte oficial**: `13SOAT - Fase 3 - Tech Challenge.pdf`
**Relação com outras specs**: `specs/003-observabilidade-datadog/` detalha a fatia de observabilidade; esta spec é o guarda-chuva da fase completa.

## Objetivo

Elevar o Garage Flow a operação corporativa com autenticação segura por CPF, arquitetura cloud reproduzível, segregação em quatro repositórios com CI/CD, observabilidade, documentação arquitetural completa e evidências finais de entrega.

## Cenários e testes

### História 1 — Autenticação de cliente por CPF com function serverless (P1)

Como cliente da oficina, preciso acessar rotas sensíveis usando meu CPF para receber um token JWT válido, sem comprometer credenciais administrativas nem dados de outros clientes.

**Teste independente**: com um CPF válido de cliente ativo, a function consulta a base e devolve JWT; com CPF inválido, inexistente ou inativo, não devolve token; rotas sensíveis rejeitam token ausente, expirado ou de outro cliente.

### História 2 — Quatro repositórios com CI/CD e deploy por ambiente (P1)

Como equipe de engenharia, preciso separar Lambda, infraestrutura Kubernetes, infraestrutura de banco e aplicação em quatro repositórios, cada um com pipeline funcional e deploy automático nas branches de homologação e produção.

**Teste independente**: um PR valida código/plano sem aplicar; merge na branch de homologação publica no ambiente de homologação; merge na branch de produção publica em produção; commits diretos nas branches protegidas são bloqueados.

### História 3 — Infraestrutura cloud obrigatória reproduzível (P1)

Como operador, preciso provisionar API Gateway, function serverless, banco gerenciado e Kubernetes escalável por Terraform/pipelines, sem assumir que os recursos antigos da fase 2 ainda existem, usando reprovisionamento greenfield reproduzível e evitando destruição/recriação indevida dos novos recursos.

**Teste independente**: após o provisionamento separado, os plans Terraform não indicam destruição/recriação indevida dos recursos novos e os deploys conectam aplicação, banco, gateway e autenticação.

### História 4 — Observabilidade corporativa (P1)

Como operador e avaliador, preciso de métricas, logs estruturados, traces, dashboards e alertas para latência, Kubernetes, uptime, ciclo de OS e falhas de integração.

**Teste independente**: critérios e tarefas detalhados em `specs/003-observabilidade-datadog/` são concluídos no ambiente autorizado.

### História 5 — Documentação, evidências e entrega acadêmica (P2)

Como avaliador, preciso de documentação arquitetural completa, READMEs por repositório, vídeo de demonstração e PDF final com links e evidências.

**Teste independente**: uma pessoa externa consegue abrir os quatro repositórios, entender propósito/execução/deploy, assistir ao vídeo e verificar autenticação, pipeline, deploy, APIs protegidas, dashboard, logs e traces.

## Requisitos oficiais consolidados

### Autenticação e API Gateway

- **FR-001**: implementar API Gateway para controle e roteamento.
- **FR-002**: proteger rotas sensíveis com autenticação via CPF.
- **FR-003**: criar function serverless que valide CPF, consulte existência/status do cliente na base e emita JWT válido.
- **FR-004**: impedir acesso indevido de cliente inexistente/inativo, token inválido/expirado ou acesso a dados de outro cliente.
- **FR-004A**: implementar notificações serverless — decisão confirmada pelo responsável em 2026-12-03 — com a aplicação publicando eventos de mudança de status e function serverless consumindo/enviando email via serviço gerenciado.

### Repositórios e CI/CD

- **FR-005**: organizar o projeto em quatro repositórios: Lambda, infraestrutura Kubernetes/Terraform, infraestrutura de banco/Terraform e aplicação principal em Kubernetes.
- **FR-006**: cada repositório deve ter CI/CD funcional e deploy automático para nuvem.
- **FR-007**: branches `main`/`master` devem ser protegidas, sem commits diretos e com merge por Pull Request.
- **FR-008**: branches de homologação e produção devem ter deploy automático.
- **FR-009**: cada repositório deve conter README com propósito, tecnologias, execução/deploy, diagrama específico e link para Swagger/Postman quando aplicável.
- **FR-010**: Dockerfiles são obrigatórios quando aplicável.

### Infraestrutura obrigatória

- **FR-011**: usar banco de dados gerenciado.
- **FR-012**: usar cluster Kubernetes com escalabilidade.
- **FR-013**: usar Terraform para provisionamento.
- **FR-014**: preservar dados e evitar recriação indevida durante a separação. **Atualização 2026-12-04:** como a infraestrutura antiga foi removida antes da separação, não há dados/state antigos aproveitáveis; o guardrail passa a valer para os recursos reprovisionados e para qualquer backup que venha a ser localizado.

### Monitoramento e observabilidade

- **FR-015**: integrar Datadog ou ferramenta equivalente; Datadog foi escolhido.
- **FR-016**: monitorar latência das APIs, CPU/memória do Kubernetes, healthchecks, uptime e falhas de processamento de OS.
- **FR-017**: produzir logs estruturados JSON com correlação entre requisições.
- **FR-018**: expor dashboards com volume diário de OS, tempo médio em Diagnóstico/Execução/Finalização e erros de integrações.
- **FR-019**: demonstrar dashboard, logs e traces no vídeo.

### Documentação e entrega

- **FR-020**: entregar diagrama de componentes incluindo nuvem, APIs, banco e monitoramento.
- **FR-021**: entregar diagrama de sequência do fluxo de autenticação e abertura de OS.
- **FR-022**: entregar RFCs para decisões técnicas relevantes e ADRs para decisões permanentes.
- **FR-023**: entregar justificativa formal do banco, ajustes do modelo relacional, diagrama ER e explicação dos relacionamentos.
- **FR-024**: produzir vídeo público/não listado de até 15 minutos demonstrando autenticação CPF, pipeline, deploy, APIs protegidas, dashboard, logs e traces.
- **FR-025**: entregar PDF no portal com links dos quatro repositórios, vídeo, documentações e confirmação do usuário `soat-architecture` adicionado a todos os repositórios.

## Decisões confirmadas pelo responsável (2026-12-03)

1. Nomes dos repositórios seguem o padrão proposto em `repo-inventory.md`; cada repo recebe apenas o conteúdo do seu escopo, sem duplicação.
2. `develop` = homologação, `main` = produção.
3. `garage-flow` permanece como repositório da aplicação.
4. Homologação/produção compartilham cluster EKS e instância RDS física com isolamento lógico.
5. Autenticação segue API Gateway + Lambda authorizer; function serverless gera o token JWT.
6. Notificações serão implementadas com arquitetura serverless.
7. Recursos existentes seriam migrados conforme estratégia das fases 2/3 do plano, sem duplicar recursos entre states/repositórios — decisão original registrada em 2026-12-03.

### Atualização operacional de 2026-12-04

A infraestrutura AWS original foi removida antes da separação e não foi encontrado backup aproveitável do Terraform state. A estratégia vigente passa a ser **reprovisionamento greenfield**: os arquivos Terraform do monorepo servem como referência de configuração, não como inventário de recursos ativos; nenhum `state mv`/importação do state antigo será assumido. Se credenciais ou backup do projeto antigo reaparecerem antes do primeiro apply, eles poderão ser usados somente para auditoria/inventário e prevenção de conflitos de nomes, mediante autorização explícita.

## Fora de escopo desta spec guarda-chuva

Esta spec não substitui especificações detalhadas de implementação. Detalhes de observabilidade ficam em `specs/003-observabilidade-datadog/`; autenticação CPF, separação de repositórios e documentação devem receber specs/PRs próprios quando forem implementados.

## Critérios de sucesso

- **SC-001**: os quatro repositórios existem, estão acessíveis ao avaliador e possuem pipelines verdes nas branches protegidas.
- **SC-002**: nenhum plano Terraform final propõe destruir/recriar RDS, EKS, gateway ou estado sem aprovação explícita.
- **SC-003**: um fluxo completo de autenticação por CPF, abertura de OS e consulta protegida é demonstrado em homologação/produção.
- **SC-004**: deploys de homologação e produção acontecem por pipeline, não por comandos manuais não rastreados.
- **SC-005**: dashboards, logs e traces exigidos são demonstrados em vídeo com dados de teste não sensíveis.
- **SC-006**: a documentação permite que o avaliador entenda arquitetura, decisões, modelo relacional, execução e deploy de cada repositório.
