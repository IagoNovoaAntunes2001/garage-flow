# Rollback e recuperacao — fase 3

**Estado:** plano local, nao executado. T042 permanece aberta ate a
verificacao de states, snapshots, workloads e permissao de recuperacao
no projeto AWS confirmado. Nunca aplicar destroy automaticamente.

1. Antes de cada acao cloud, conferir identidade do project, selected
   Region, plano/spend limit e custos estimados; inventariar states,
   snapshots e recursos `project=garage-flow`, sem tocar DossiVerde.
2. Plataforma: se a segunda passagem do gateway falhar, desabilitar
   apenas rota de login/rotas CUSTOMER com plan revisado e novo checkpoint;
   **manter** tracking/aprovacao por token opaco e rotas ADMIN existentes.
   Nao apagar VPC/EKS/NLB/state enquanto function/app/banco dependerem deles.
3. Banco: backup automatizado e `prevent_destroy` protegem contra remocao
   inadvertida, mas nao substituem restore testado. Identificar ponto de
   recuperacao, reter snapshot, testar restore em destino novo aprovado e
   preservar bancos logicos homolog/prod antes de cutover. Consultar
   `garage-flow-infra-database/docs/database-bootstrap.md`.
4. Functions: se login/authorizer falharem, interromper nova entrada no
   gateway sem revogar links opacos em uso. Manter logs/segredos e rever
   tempo de expiracao dos JWT emitidos. Reverter zip por versao anterior
   aprovada; rotacao de JWT CUSTOMER invalida todos os tokens existentes.
5. Aplicacao: parar rollout do namespace afetado; preservar imagem
   anterior, manifests e banco antes de retornar versao. Flyway nao faz
   downgrade automatico: alteracoes de schema exigem plano proprio.
6. Ao encerrar recursos com custo, registrar evidencias, custo acumulado,
   snapshots/state e retencao por servico; executar somente a ordem de
   desligamento e plans **especificamente aprovados**, sem `destroy`
   transversal ou remocao de recursos de outros projetos.

A inspecao inicial e parte da homologacao temporaria ja foram executadas.
Este documento permanece como plano de rollback/recuperacao: nenhum restore,
teardown, destroy, alteracao de IAM, operacao GitHub ou instalacao Datadog foi
autorizado por ele. Antes de qualquer acao futura, reconfirmar project,
selected Region, plano/spend limit, custos e inventario Garage Flow.
