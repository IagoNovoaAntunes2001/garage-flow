# Especificação OpenAPI

[openapi.json](openapi.json) é a especificação completa gerada pela aplicação da fase 2 e pode ser importada em ferramentas compatíveis, como Postman. Os caminhos incluem `/api/v1`; o servidor usa a origem que servir o documento. A interface Swagger e o documento gerado ao vivo estão disponíveis no perfil `local`, respectivamente em `/swagger-ui.html` e `/v3/api-docs`.

O arquivo foi exportado a partir de uma imagem construída com o código atual. A verificação `OpenApiContractIntegrationTest` compara rotas, esquemas e configurações de segurança do arquivo com os gerados pela aplicação, excluindo apenas controladores e esquemas auxiliares existentes no perfil de teste. Ao alterar a API, execute a aplicação atual no perfil local, obtenha `/v3/api-docs`, substitua a URL do servidor pela origem `/`, atualize o arquivo e execute os testes antes de publicar. Não inclua tokens ou credenciais no arquivo.

## Fase 3: Postman e login por CPF

- [garage-flow.postman_collection.json](garage-flow.postman_collection.json) é uma coleção Postman v2.1 gerada a partir do `openapi.json`, com a rota pública `POST /api/v1/auth/customer/token` (Lambda de autenticação por CPF; contrato em `garage-flow-auth-lambda/docs/openapi-auth.yaml`).
- As requisições `Admin token` e `Customer token` gravam `adminToken`/`customerToken` nas variáveis da coleção; as demais rotas as usam via Bearer. Preencha `baseUrl` (URL do API Gateway), `adminUsername`, `adminPassword`, `customerCpf` (sintético), `integrationToken` e `serviceOrderToken` localmente. Nunca versione valores reais.
- Rotas `/api/v1/admin/**` exigem papel ADMIN e `/api/v1/customer/**` exigem CUSTOMER; o authorizer do gateway nega o acesso sem token válido (401/403). Corpos `POST/PUT` partem vazios; consulte o schema no `openapi.json`.
- O `openapi.json` não foi alterado: a rota de login pertence à function e é documentada no repositório dela.
