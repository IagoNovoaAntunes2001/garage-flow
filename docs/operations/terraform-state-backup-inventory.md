# Inventário de backup do Terraform state antigo e decisão greenfield

**Data**: 2026-12-04
**Escopo**: verificar se existe backup aproveitável do Terraform state da fase 2 antes da separação/reprovisionamento da fase 3.
**Resultado**: **não há backup aproveitável confirmado; a estratégia vigente é reprovisionamento greenfield.**

## Limites da verificação

- Nenhum conteúdo de Terraform state foi baixado, lido, copiado ou persistido neste repositório.
- Nenhum `aws login`, criação/alteração de recurso, `terraform apply`, `terraform destroy`, `terraform state mv` ou operação de billing foi executado.
- As consultas AWS foram somente leitura de identidade/metadados/inventário e não alteraram recursos.
- Arquivos de state de outros projetos encontrados por nome não foram abertos nem inspecionados.

## Evidências obtidas

| Verificação | Resultado | Interpretação |
| --- | --- | --- |
| Diretório documentado `~/.garage-flow-state-backups` | existe com permissão restrita, mas está vazio | o procedimento foi preparado, porém não há backup local do state antigo |
| Busca limitada por nomes de arquivos em locais prováveis (`Downloads`, `Documents`, `Desktop`, `AndroidStudioProjects`) | não encontrou backup do Garage Flow; apenas states locais de outro projeto foram vistos por nome e não inspecionados | nenhuma evidência local adicional de backup aproveitável |
| Histórico documentado em `phase-3-full-handoff.md` no commit `29734c1`, anterior à consolidação dos handoffs, e em `infra/README.md` | execução do backup estava bloqueada em 2026-12-03 por reautenticação AWS pendente | reforça que o script chegou a ser criado, mas não há evidência de execução concluída |
| Identidade AWS atualmente acessível | autenticada em projeto diferente do projeto original da fase 2 (sufixo `6576`) | a sessão atual não representa o projeto que continha o backend antigo |
| Metadados do bucket original `garage-flow-tfstate-361659539017-us-east-2` | `HeadBucket` e `HeadObject` retornaram `403 Forbidden`; `ListObjectVersions` retornou `AllAccessDisabled` | não foi possível confirmar existência/conteúdo/versões do objeto; em qualquer hipótese, ele não está aproveitável pela identidade atual |
| Inventário somente leitura em `us-east-2` do projeto atual | sem clusters EKS, instâncias RDS, instâncias EC2 não terminadas ou repositórios ECR do Garage Flow | não há infraestrutura ativa da fase 2 que possa ser migrada ou reutilizada |
| Recursos Lambda/API Gateway visíveis no projeto atual | pertencem ao DossiVerde | fora de escopo; não foram alterados nem usados |

## Decisão operacional

1. Adotar **reprovisionamento greenfield** para `garage-flow-infra-database`, `garage-flow-infra-kubernetes` e `garage-flow-auth-lambda`.
2. Tratar os arquivos Terraform existentes no monorepo como **referência de configuração**, não como inventário de recursos ativos.
3. Não executar `terraform state mv`, importação ou restauração presumida do state antigo.
4. Se credenciais, backup ou acesso ao projeto antigo reaparecerem **antes do primeiro apply**, usá-los somente para auditoria/inventário e prevenção de conflitos de nomes, mediante autorização explícita. Depois do primeiro apply greenfield, essa possibilidade deixa de ter efeito prático sobre a estratégia.
5. Criar backends novos e separados por repositório/ambiente somente após checkpoint de projeto/região/plano/spend limit/custo, conforme o handoff operacional ativo em `docs/operations/phase-3-post-main-handoff.md`.
6. Após o provisionamento dos novos states, passar a exigir backup/retensão dos **novos** states antes de operações sensíveis.

## Ressalvas

- A consulta remota não prova que o objeto antigo nunca existiu nem que foi apagado; prova apenas que ele não está acessível/aproveitável pela identidade autorizada atualmente disponível.
- A ausência de backup não foi causada por esta sessão: a infraestrutura original já havia sido removida por custo antes desta verificação.
- Nada neste documento autoriza provisionamento AWS. O primeiro apply continua dependendo de estimativa de custo, confirmação do projeto/região/plano/spend limit e aprovação explícita.
