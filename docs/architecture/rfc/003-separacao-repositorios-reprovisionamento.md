# RFC-003: Separação do monorepo em quatro repositórios com reprovisionamento greenfield

**Status**: aprovada
**Data**: 2026-12-04
**Autor(es)**: equipe Garage Flow
**Revisores**: responsável pelo projeto
**Relacionamentos**: ADR-005, T004, T009–T013, T029–T038 da spec 004, `docs/operations/terraform-state-backup-inventory.md`

## 1. Contexto e problema

A estratégia original da spec 004 presumia migrar endereços Terraform de um state monolítico da fase 2 para states separados por repositório. Essa premissa foi invalidada antes da implementação: a infraestrutura AWS original foi removida por custo e a verificação de 2026-12-04 não encontrou backup aproveitável do state antigo.

Os quatro repositórios exigidos já existem, mas os três novos ainda contêm apenas README inicial. É necessário separar responsabilidades sem duplicar conteúdo nem recursos, sem fingir migração de uma infraestrutura inexistente e sem executar apply antes dos checkpoints de custo/risco.

## 2. Objetivos e não-objetivos

**Objetivos**:

- reprovisionar a infraestrutura da fase 3 de forma limpa, reproduzível e auditável;
- separar Terraform por repositório, backend e ambiente/partição lógica adequada;
- usar o Terraform antigo do monorepo apenas como referência de configuração;
- impedir duplicação de recursos entre states e repositórios;
- registrar inventário documental dos endereços planejados antes do primeiro apply.

**Não-objetivos**:

- restaurar dados da infraestrutura antiga, que já havia sido removida;
- executar `state mv`, importação ou recuperação presumida do state legado;
- autorizar criação de recursos AWS nesta RFC;
- alterar proteções de branches, colaboradores, billing ou spend limit.

## 3. Proposta

1. Registrar formalmente a ausência de backup aproveitável e a decisão greenfield em ADR-005.
2. Inventariar documentalmente, em T029, os endereços Terraform planejados a partir dos arquivos do monorepo, separando o que pertence a banco, plataforma Kubernetes/gateway e functions.
3. Criar estruturas Terraform novas nos repositórios próprios com backends separados por repositório e ambiente/partição lógica. A topologia exata das chaves deverá refletir a decisão de homologação/produção compartilhada e será fechada antes do primeiro apply, sem contradizer o requisito de isolamento lógico.
4. Provisionar primeiro a fundação mínima de banco/plataforma em homologação, com a menor capacidade que demonstre os requisitos e somente após estimativa de custo atualizada.
5. Usar `terraform_remote_state` read-only ou data sources controlados para dependências unidirecionais: plataforma → banco/functions → aplicação, sem dependência circular.
6. Exigir `fmt`, `validate` e `plan` não destrutivo em PR; apply somente por pipelines autorizadas em `develop`/`main` ou ação manual excepcional documentada, conforme o desenho final de governança.
7. Revalidar todo plan subsequente contra destroy/recreate inesperado. O primeiro plan greenfield naturalmente conterá criações; o critério de segurança passa a ser ausência de destruição/recriação indevida depois que os recursos forem provisionados.
8. Remover a configuração Terraform monolítica do repositório da aplicação somente depois que os novos states estiverem validados e os links/runbooks de transição estiverem publicados.

## 4. Alternativas consideradas

| Alternativa | Prós | Contras | Motivo da rejeição/adoção |
| --- | --- | --- | --- |
| Migrar o state antigo para os novos repositórios | evitaria recriação se recursos ainda existissem | infraestrutura removida; backup não aproveitável; risco de fingir controle sobre recursos inexistentes | rejeitada por inviabilidade factual |
| Reprovisionamento greenfield com Terraform separado | reproduzível, auditável, sem dependência de estado legado | perda já ocorrida não é recuperada; custo de nova infraestrutura; exige cuidado com conflitos de nomes | **adotada** |
| Recriação manual pelo console | rápida para demonstração pontual | não reproduzível, viola requisito Terraform e dificulta CI/CD | rejeitada |
| Esperar indefinidamente por acesso ao projeto antigo | preservaria chance de auditoria | bloqueia a fase sem evidência de que acesso/backup voltará | rejeitada; auditoria somente se acesso reaparecer antes do primeiro apply |

## 5. Segurança e privacidade

- Terraform state pode conter dados sensíveis e nunca deve ser copiado para o repositório ou impresso em logs.
- Backends novos precisam de criptografia, versionamento, bloqueio de acesso público, TLS e bloqueio concorrente adequado.
- Segredos não serão gravados em tfvars, workflows ou plaintext no state quando houver alternativa gerenciada; referências por ARN são preferíveis.
- Recursos DossiVerde existentes no projeto AWS atual são externos ao escopo e não devem ser usados, alterados ou removidos.
- A convenção de nomes/tags `project=garage-flow` e `env` deve reduzir risco de colisão e facilitar inventário.

## 6. Custos e operação

Esta RFC não cria custo. Os custos começarão apenas no primeiro apply autorizado. Antes dele, é obrigatório montar estimativa com preços atuais da região selecionada, confirmar plano FREE/PAID, spend limit, janela de uso e critério de desligamento.

A estratégia greenfield elimina custo de preservação de recursos antigos, mas cria custo novo de EKS, nodes, NAT, RDS, gateway, ECR, logs, segredos e observabilidade. A menor capacidade compatível com a demonstração deve ser usada, e produção não precisa permanecer ligada continuamente se o objetivo acadêmico não exigir.

## 7. Plano de implementação e validação

1. Concluir esta reconciliação documental na branch `feature/fase3-corporativa`.
2. Configurar governança dos repositórios e skeletons CI/CD sem custo AWS.
3. Fechar contratos de backend/state e estimativa de custo antes de qualquer login/apply.
4. Provisionar homologação em etapas, com checkpoint antes de cada apply.
5. Validar planos subsequentes sem destroy/recreate inesperado, conectividade aplicação/banco/gateway e ausência de segredos em logs/state exposto.
6. Somente depois repetir produção ou partição lógica equivalente.

Rollback antes do primeiro apply é simples: não criar recursos. Depois do apply, rollback exige plano revisado, snapshot/backup quando aplicável e autorização explícita; `terraform destroy` não é operação de rotina.

## 8. Questões em aberto

- Topologia final das chaves de backend por repositório/ambiente, considerando o compartilhamento físico de cluster/RDS e isolamento lógico.
- Capacidade mínima e estimativa atualizada de custo na região selecionada.
- Se o responsável deseja tentar algum acesso adicional ao projeto antigo somente para auditoria antes do primeiro apply.

## 9. Desfecho

Aprovada em 2026-12-04 para orientar a implementação da spec 004. A decisão permanente é consolidada em ADR-005. Esta RFC não autoriza por si só nenhuma ação externa com custo ou efeito real.
