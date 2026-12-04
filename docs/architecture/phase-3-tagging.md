# Convenção única de tags e nomes — fase 3

**Data**: 2026-12-04
**Status**: aprovada para implementação greenfield
**Escopo**: todos os recursos AWS/Terraform e artefatos operacionais dos quatro repositórios, quando o serviço suportar tags.

## Tags obrigatórias

| Tag | Valor | Observação |
| --- | --- | --- |
| `project` | `garage-flow` | valor fixo em todos os recursos |
| `env` | `homologacao`, `producao` ou `shared` | usar `shared` somente quando o recurso físico for compartilhado pelos dois ambientes e tiver um único state dono |
| `service` | `garage-flow`, `garage-flow-auth`, `garage-flow-notifications`, `garage-flow-infra-kubernetes` ou `garage-flow-infra-database` | identificar o serviço/repositório dono sem duplicar propriedade |
| `owner` | `garage-flow-team` | valor neutro aprovado em 2026-12-04 |
| `cost-center` | `fiap-soat` | valor neutro aprovado em 2026-12-04 |

## Identificação de versão

- Recursos implantáveis e artefatos devem usar commit SHA, tag de imagem ou versão explícita.
- `latest` não é identificação final aceitável para evidência ou deploy.
- Tags Datadog de telemetria seguem `service`/`version`/`env`; `env` não deve virar `environment` em alguns artefatos e `env` em outros sem motivo documentado.

## Nomes

- Preferir ASCII minúsculo, hífen e prefixo `garage-flow`.
- Recursos particionados por ambiente devem incluir `homologacao` ou `producao` no nome quando isso não causar duplicação de recurso compartilhado.
- Recursos compartilhados devem ter um único nome/state dono e ser consumidos pelos demais por referência read-only.
- Nenhum nome/tag/log deve conter CPF completo, segredo, e-mail de destinatário de alerta ou token.

## Regra de states e ambientes

- `develop` publica homologação; `main` publica produção.
- Homologação e produção compartilham cluster/RDS físicos por decisão de custo, mas exigem isolamento lógico demonstrável.
- Quando houver recursos específicos de ambiente, as chaves de backend devem refletir repositório e ambiente/partição. Quando o recurso for compartilhado, deve existir exatamente um state dono. A topologia final das chaves continua pendente antes do primeiro apply, conforme RFC-003.

## Verificação antes do primeiro apply

- [ ] `project`, `env`, `service`, `owner` e `cost-center` presentes sempre que suportados;
- [ ] nenhum recurso compartilhado duplicado entre states;
- [ ] nenhuma tag com dado pessoal/sensível;
- [ ] estimativa de custo e spend limit confirmados;
- [ ] procedimento de desligamento/retensão definido.
