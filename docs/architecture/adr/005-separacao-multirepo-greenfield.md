# ADR-005: Separação de monorepo para quatro repositórios com reprovisionamento greenfield

**Status**: aceito
**Data**: 2026-12-04
**Contexto relacionado**: RFC-003, T004 e T029–T038 da spec 004, `docs/operations/terraform-state-backup-inventory.md`

## Contexto

A spec 004 foi planejada inicialmente em torno de uma migração controlada do Terraform state monolítico da fase 2 para states separados por repositório. Antes da implementação corporativa, a infraestrutura AWS original foi removida por custo. Em 2026-12-04, a verificação documentada encontrou o diretório local de backups vazio e não conseguiu confirmar objeto/versões no bucket original por metadados, usando a identidade AWS atualmente disponível. Nenhum conteúdo de state foi baixado.

Continuar descrevendo o trabalho como “migração de state” seria incorreto e perigoso: poderia induzir `state mv`, importação ou expectativa de preservação de recursos que não existem mais. Ao mesmo tempo, o enunciado continua exigindo Terraform reproduzível, quatro repositórios, CI/CD e infraestrutura cloud real.

## Decisão

A separação do monorepo em quatro repositórios será executada com **reprovisionamento greenfield** da infraestrutura AWS/Terraform.

Consequências específicas da decisão:

- os arquivos Terraform do monorepo servem somente como referência de configuração e inventário documental;
- nenhum `terraform state mv`, importação ou restauração do state antigo será assumido;
- cada recurso novo será criado e controlado em exatamente um state novo, sem duplicação entre repositórios;
- backends novos serão separados por repositório e ambiente/partição lógica conforme o desenho final validado antes do primeiro apply;
- qualquer backup/acesso ao projeto antigo que reapareça antes do primeiro apply poderá ser usado somente para auditoria e prevenção de conflitos de nomes, mediante autorização explícita;
- o primeiro apply continua bloqueado até confirmação de projeto/região/plano/spend limit, estimativa de custo, janela de uso e critério de desligamento.

## Consequências

**Positivas**:

- a infraestrutura nova nasce reproduzível e alinhada aos quatro repositórios exigidos;
- elimina dependência de um state legado inacessível e de procedimentos arriscados de `state mv`;
- reduz ambiguidade operacional: criação greenfield é explicitamente esperada no primeiro plano;
- facilita revisão de tags, custos, menor capacidade e guardrails desde o início.

**Negativas/custos aceitos**:

- dados e recursos da infraestrutura antiga não serão recuperados por esta estratégia; essa perda já havia ocorrido antes da decisão;
- haverá custo novo de reprovisionamento e necessidade de desligamento/retenção conscientes;
- nomes antigos podem conflitar se recursos órfãos existirem fora do inventário atual; por isso a auditoria de nomes permanece obrigatória antes do apply;
- a validação de observabilidade em kind não cobre EKS/AWS e precisará ser repetida no ambiente real.

**Neutras/operacionais**:

- T004 da spec 004 é encerrada como decisão documentada, não como backup executado;
- T029, T032 e T036 passam a tratar inventário/provisionamento greenfield, não migração do state antigo;
- T054–T058 permanecem abertas até revalidação no EKS/AWS real;
- novos states deverão ter backup/retensão considerados depois do provisionamento.

## Notas de implementação

- Evidência operacional: `docs/operations/terraform-state-backup-inventory.md`.
- Proposta arquitetural: `docs/architecture/rfc/003-separacao-repositorios-reprovisionamento.md`.
- Contratos entre repositórios: `docs/architecture/phase-3-repo-contracts.md`.
- Inventário de arquivos/responsabilidades: `specs/004-fase-3-corporativa/repo-inventory.md`.
