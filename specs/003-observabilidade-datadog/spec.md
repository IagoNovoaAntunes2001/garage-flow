# Especificação: Observabilidade Datadog da fase 3

**Branch**: `feature/fase3-observabilidade-datadog`

**Criada**: 2026-12-03

**Estado**: Rascunho validado

**Entrada**: direção do usuário para continuar o Garage Flow na fase 3 com foco em Datadog e observabilidade, após a fase 2 já implementada, agora validada contra o enunciado oficial `13SOAT - Fase 3 - Tech Challenge`.

## Cenários e testes

### História de usuário 1 — Telemetria segura da aplicação (Prioridade: P1)

Como operador da plataforma, preciso que a aplicação emita logs, métricas e traces correlacionáveis para investigar falhas e entender o comportamento das ordens de serviço sem expor dados sensíveis.

**Por que esta prioridade**: sem telemetria segura na aplicação, dashboards, alertas e diagnósticos não têm fonte confiável. Esta é a base do MVP de observabilidade.

**Teste independente**: executar a aplicação em ambiente não produtivo, gerar requisições autenticadas e transições controladas de OS e confirmar que logs, métricas e traces aparecem com identificadores correlacionáveis e sem segredos ou documentos completos.

**Cenários de aceitação**:

1. **Dado** uma requisição HTTP sem identificador de correlação, **quando** ela é processada, **então** a resposta, os logs e o trace associado recebem identificadores correlacionáveis.
2. **Dado** uma requisição com identificador de correlação válido, **quando** ela é processada, **então** o mesmo identificador é preservado na resposta e nos registros operacionais.
3. **Dado** uma transição válida de OS, **quando** ela é confirmada, **então** a telemetria registra o evento com situação, resultado e referência técnica da OS, sem documento completo, token, senha ou conteúdo pessoal desnecessário.
4. **Dado** o coletor de telemetria indisponível, **quando** a aplicação executa um fluxo de negócio, **então** o fluxo não é bloqueado e a indisponibilidade é detectável operacionalmente.

---

### História de usuário 2 — Visibilidade da plataforma Kubernetes e AWS (Prioridade: P1)

Como operador da plataforma, preciso acompanhar saúde, capacidade e disponibilidade dos recursos que executam a aplicação para distinguir falha de negócio, falha de aplicação e falha de infraestrutura.

**Por que esta prioridade**: a fase 2 já coloca a aplicação em EKS com RDS, API Gateway e Lambda authorizer; observar somente a aplicação não explica gargalos nem indisponibilidade da plataforma.

**Teste independente**: em ambiente autorizado, gerar carga controlada e verificar que uso de CPU/memória, réplicas, reinicializações, disponibilidade de pods, estado do banco e sinais das integrações AWS aparecem no Datadog.

**Cenários de aceitação**:

1. **Dado** a aplicação implantada no cluster, **quando** ocorre carga controlada, **então** CPU, memória, réplicas e estado de prontidão ficam visíveis por serviço e ambiente.
2. **Dado** uma reinicialização ou falha de pod, **quando** ela ocorre, **então** o evento pode ser encontrado com horário, workload e motivo técnico resumido.
3. **Dado** o RDS e as integrações AWS habilitadas, **quando** a plataforma é consultada, **então** métricas mínimas de banco, gateway e authorizer estão disponíveis ou sua ausência é explicitamente registrada como pendência.

---

### História de usuário 3 — Dashboards operacionais e de negócio (Prioridade: P2)

Como equipe técnica e avaliadora da fase, preciso de dashboards claros para demonstrar saúde da aplicação, capacidade da plataforma e indicadores do ciclo de ordens de serviço.

**Por que esta prioridade**: os dados coletados só se tornam úteis para operação e avaliação quando transformados em visualizações acionáveis.

**Teste independente**: gerar tráfego, criar e movimentar OS em ambiente de validação e confirmar que os painéis atualizam com latência, erros, volume diário de OS, tempo médio por situação e erros de integração.

**Cenários de aceitação**:

1. **Dado** tráfego recente na API, **quando** o dashboard operacional é aberto, **então** ele apresenta taxa de requisições, erros, latência e saturação de recursos com atraso máximo de cinco minutos.
2. **Dado** ordens criadas e movimentadas na validação, **quando** o dashboard de negócio é aberto, **então** ele apresenta volume diário de OS, tempo médio em Diagnóstico, Execução e Finalização e erros de integração.
3. **Dado** um espectador sem contexto do ambiente, **quando** abre o dashboard, **então** consegue identificar ambiente, serviço, versão e período analisado.

---

### História de usuário 4 — Alertas acionáveis (Prioridade: P2)

Como operador de plantão, preciso receber alertas quando falhas críticas de processamento, indisponibilidade, erros excessivos ou saturação ameaçarem a operação.

**Por que esta prioridade**: dashboards dependem de observação manual; alertas reduzem tempo de descoberta de falhas críticas e são exigidos para operação corporativa.

**Teste independente**: provocar uma falha controlada em ambiente de validação e confirmar que o alerta correto dispara, contém contexto suficiente e referencia um procedimento de investigação.

**Cenários de aceitação**:

1. **Dado** uma falha repetida no processamento de notificação ou integração de OS, **quando** o limite configurado é atingido, **então** um alerta é disparado em até cinco minutos.
2. **Dado** indisponibilidade da aplicação ou ausência de telemetria, **quando** ela persiste pelo período definido, **então** um alerta distinto é disparado sem depender de observação manual do dashboard.
3. **Dado** um alerta resolvido, **quando** a condição volta ao normal, **então** a recuperação também é visível e registrada.

---

### História de usuário 5 — Evidências e operação reproduzível (Prioridade: P3)

Como mantenedor e avaliador, preciso de documentação e evidências reproduzíveis para entender o que foi configurado, validar privacidade, repetir a instalação e identificar pendências sem depender de conhecimento verbal.

**Por que esta prioridade**: a entrega da fase exige demonstração e rastreabilidade; documentação evita configuração única e não reproduzível.

**Teste independente**: seguir o quickstart em um ambiente limpo ou conta autorizada e produzir as mesmas evidências sem intervenção do autor original.

**Cenários de aceitação**:

1. **Dado** um operador com acesso autorizado, **quando** segue o quickstart, **então** consegue habilitar ou validar a observabilidade sem editar segredos no repositório.
2. **Dado** uma validação concluída, **quando** as evidências são revisadas, **então** elas mostram métricas, logs, traces, dashboards, alertas, limitações e decisões de privacidade.
3. **Dado** a ausência de autorização para alterar nuvem ou conta Datadog, **quando** o plano é executado, **então** a pendência fica explícita e nenhum recurso é criado ou modificado implicitamente.

### Casos de borda

- O coletor ou a conta Datadog fica indisponível sem bloquear abertura, consulta ou transição de OS.
- Amostragem de traces pode impedir encontrar um trace específico; logs precisam manter identificadores mesmo quando o trace não foi retido.
- Identificadores de OS não devem virar dimensões de métricas de alta cardinalidade; agregações precisam usar dimensões controladas.
- Eventos de teste não podem ser misturados com telemetria de produção; ambiente e versão precisam ser distinguíveis.
- Reinício de pod durante coleta não pode produzir falsa conclusão de indisponibilidade da aplicação sem checar readiness e estado do workload.
- Logs de erro precisam preservar diagnóstico técnico sem stack ou dados excessivos em respostas externas e sem segredos em telemetria.
- Alterações entre ambientes local, CI, homologação e demonstração AWS precisam ser explícitas para evitar envio acidental para a conta errada.

## Requisitos

### Requisitos funcionais e de entrega

- **FR-001**: Emitir logs estruturados em formato legível por máquina, contendo timestamp, nível, logger, mensagem, identificador de correlação e contexto técnico controlado.
- **FR-002**: Propagar ou gerar identificador de correlação em requisições HTTP e preservá-lo em respostas, logs e, quando aplicável, traces.
- **FR-003**: Correlacionar logs e traces por identificadores compatíveis com a plataforma de observabilidade adotada.
- **FR-004**: Instrumentar requisições HTTP, acesso ao banco e integrações críticas com traces distribuídos e atributos controlados.
- **FR-005**: Expor métricas técnicas de requisições por volume, duração, erros e saturação de recursos da aplicação.
- **FR-006**: Emitir métricas de negócio para volume diário de OS, transições de situação, duração por etapa e falhas de integração/processamento, usando dimensões de baixa cardinalidade.
- **FR-007**: Coletar métricas e eventos de Kubernetes necessários para CPU, memória, réplicas, reinicializações, readiness, saúde de nodes/pods e comportamento de escala.
- **FR-008**: Coletar ou documentar a indisponibilidade de métricas mínimas de RDS, API Gateway e Lambda authorizer quando esses recursos estiverem habilitados no ambiente AWS.
- **FR-009**: Padronizar etiquetas/dimensões de ambiente, serviço, versão e projeto em logs, métricas e traces.
- **FR-010**: Impedir envio intencional de senhas, tokens, segredos, documentos completos, cargas úteis pessoais ou conteúdo de autenticação para a telemetria.
- **FR-011**: Manter endpoints ou canais de métricas operacionais inacessíveis ao público externo e compatíveis com a coleta interna autorizada.
- **FR-012**: Permitir validação local e testes automatizados da instrumentação sem depender de credenciais reais da conta Datadog.
- **FR-013**: Manter credenciais e chaves da plataforma fora do repositório, com configuração externa documentada.
- **FR-014**: Separar telemetria de desenvolvimento, validação e demonstração para impedir contaminação de indicadores e alertas.
- **FR-015**: Disponibilizar dashboard operacional com latência, erros, volume de requisições, saúde e saturação de recursos.
- **FR-016**: Disponibilizar dashboard de negócio com volume diário de OS, tempo médio nas situações Diagnóstico, Execução e Finalização e erros de integração.
- **FR-017**: Configurar alertas acionáveis para falhas repetidas de processamento/integração de OS, indisponibilidade, erros excessivos e saturação crítica.
- **FR-018**: Associar cada alerta a severidade, contexto de diagnóstico e procedimento inicial de investigação.
- **FR-019**: Documentar instalação, validação, custos/limites relevantes, permissões necessárias, remoção ou desativação segura e pendências.
- **FR-020**: Registrar evidências de validação suficientes para demonstrar métricas, logs, traces, dashboards e alertas sem expor segredos.

### Entidades-chave

- **Evento de telemetria**: registro de log, métrica, trace ou evento operacional com timestamp, serviço, ambiente, versão, severidade e atributos controlados.
- **Indicador operacional**: medição agregável de requisições, recursos, ciclo de OS ou integração, com unidade, dimensões permitidas e fonte.
- **Dashboard**: composição visual de indicadores voltada a operação, negócio ou avaliação, com público e período identificáveis.
- **Alerta operacional**: condição avaliada sobre indicadores ou ausência de dados, com severidade, destino, estado e procedimento de resposta.
- **Resumo do ciclo da OS**: representação agregada de quantidade, situação e duração das etapas de ordens, sem documentos ou dados pessoais completos.

## Critérios de sucesso

### Resultados mensuráveis

- **SC-001**: em pelo menos 20 requisições de validação, 100% dos logs analisados contêm identificador de correlação válido e não vazio.
- **SC-002**: um operador consegue localizar logs, métricas e traces relacionados a uma requisição de teste em até dois minutos usando o identificador de correlação ou identificadores equivalentes.
- **SC-003**: os dashboards principais refletem atividade de validação em até cinco minutos após sua ocorrência, dentro das limitações documentadas de amostragem e coleta.
- **SC-004**: uma falha controlada de integração ou processamento de OS gera alerta em até cinco minutos após atingir o limite configurado.
- **SC-005**: em uma amostra de pelo menos 50 eventos de log/traces da validação, não há senhas, tokens, segredos, documentos completos ou payloads pessoais desnecessários.
- **SC-006**: a aplicação mantém seu comportamento de negócio em teste automatizado e manual mesmo com a exportação de telemetria desabilitada ou o coletor indisponível.
- **SC-007**: a instrumentação não causa regressão além do orçamento de desempenho aprovado para fluxos críticos, com medição documentada antes da liberação.
- **SC-008**: uma segunda pessoa consegue executar o quickstart e reproduzir as evidências principais sem instruções verbais adicionais.

## Premissas

- Este trabalho cobre a fatia de **observabilidade/Datadog** da fase 3; eventual migração para quatro repositórios, autenticação CPF por função serverless e demais requisitos corporativos ficam fora desta feature.
- O ambiente-alvo é Kubernetes/EKS com RDS, API Gateway e Lambda quando provisionados. A infraestrutura AWS da fase 2 foi removida por custo; a validação observada em 2026-12-03/04 ocorreu em kind local e **não comprova** comportamento em EKS nem integração de recursos AWS.
- A organização Datadog compartilhada foi autorizada para a validação acadêmica com segregação `Garage Flow —`/`project:garage-flow`; credenciais e canal de alerta permanecem fora do repositório.
- Os dois dashboards e nove monitores foram aplicados e reconciliados; o dashboard de OS usa as tags de status minúsculas observadas. Os testes controlados T039/T040 foram concluídos em kind local, com recuperação dos monitores esparsos após correção autorizada com `default_zero`. A lacuna de AWS/EKS real permanece.
- As validações destrutivas ou geradoras de custo serão feitas apenas em ambiente autorizado e não produtivo.
- O enunciado oficial `13SOAT - Fase 3 - Tech Challenge` foi revisado; esta especificação recorta deliberadamente os requisitos de monitoramento/observabilidade e demonstração de logs/traces. Autenticação por CPF, segregação em quatro repositórios, documentação arquitetural completa, vídeo e entrega no portal são requisitos da fase, mas ficam fora desta feature e precisam de planejamento próprio.
- Métricas de negócio serão agregadas e não substituirão relatórios de domínio nem o endpoint administrativo existente de tempo médio de execução.
