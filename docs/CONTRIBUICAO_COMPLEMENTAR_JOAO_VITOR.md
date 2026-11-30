# Contribuição complementar — João Vitor Gonçalves Ribeiro

Esta entrega adicional complementa a infraestrutura e o catálogo do projeto. Ela não substitui nem reivindica a autoria dos PRs anteriores das issues #63 e #68.

## Implementações incluídas

- `GET /api/lotes` expõe `precoBaseKg`; Angular exibe o valor em BRL/kg ou “Sob consulta”.
- Gestão do vendedor: consulta individual, listagem paginada, atualização e encerramento dos próprios lotes.
- Upload de fotos com limite de 3 arquivos e 2 MB por arquivo, allowlist JPEG/PNG/WebP, verificação de assinatura, MIME de resposta e nomes UUID.
- Formulário Angular envia arquivos após criar o lote e oferece retry do upload sem duplicar o anúncio.
- Persistência de fotografias no volume Docker.
- Verificações de saúde de API e Nginx, com dependência saudável no Compose.
- Hardening de headers, limites de upload e controle de propriedade/autorização.
- CI inclui validação do modelo Docker Compose; Node/npm são fixados para a versão requerida pelo Angular do repositório.
- Testes backend para preço, gestão, permissão, tamanho/MIME/assinatura e upload; testes frontend para preço e envio multipart/retry.
- C4 complementar e instruções de branch protection.

## Endpoints adicionais

| Método | Rota | Acesso |
|---|---|---|
| GET | `/api/lotes/meus` | Vendedor/Admin |
| GET | `/api/lotes/{id}` | Vendedor/Comprador/Admin, respeitando visibilidade |
| PUT | `/api/lotes/{id}` | Proprietário/Admin |
| PATCH | `/api/lotes/{id}/encerrar` | Proprietário/Admin |
| POST | `/api/lotes/{id}/fotos` | Proprietário/Admin |
| GET | `/api/uploads/{nome}` | Público para imagens cadastradas |

## Testes a executar antes do merge

```bash
npm --prefix frontend ci
npm --prefix frontend run test -- --watch=false
npm --prefix frontend run build -- --configuration production
mvn --batch-mode -Dtest=LoteConsultaControllerTests,LoteGestaoControllerTests,FotoLoteControllerTests test
mvn --batch-mode clean verify
docker compose config --quiet
docker compose up --build -d
docker compose ps
```

## Limites conhecidos

- Healthchecks verificam disponibilidade básica, não oferecem monitoramento histórico, alertas ou tracing.
- A ativação de branch protection exige permissão administrativa e é manual.
- O pipeline executa testes unitários/componentes e integração MockMvc; um teste E2E de navegador com Playwright não foi adicionado porque o repositório `develop` não contém Playwright como dependência.
- Os testes automatizados, build e Docker devem ser executados no ambiente do projeto antes do merge; não se deve marcar como aprovados com base apenas na preparação do patch.
