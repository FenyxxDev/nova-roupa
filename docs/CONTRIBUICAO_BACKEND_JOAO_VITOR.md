# Contribuição complementar de backend — João Vitor Gonçalves Ribeiro

## Escopo

Esta contribuição complementa o contrato do catálogo e as rotas de gestão de lotes:

- `GET /api/lotes/meus`: pagina os lotes do vendedor autenticado.
- `GET /api/lotes/{id}`: consulta um lote, respeitando o proprietário (ou `ROLE_ADMIN`).
- `PUT /api/lotes/{id}`: atualiza os dados do próprio lote.
- `PATCH /api/lotes/{id}/encerrar`: encerra o anúncio sem permitir reabertura.
- `POST /api/lotes/{id}/fotos`: recebe de 1 a 3 imagens JPEG, PNG ou WebP, até 2 MB por arquivo.
- `GET /api/uploads/{nome}`: entrega uma foto persistida; somente esta rota de leitura de uploads é pública.
- `GET /api/lotes` passa a incluir `precoBaseKg` no DTO público, usado pela vitrine Angular.

## Persistência e configuração

- As imagens são gravadas em `APP_STORAGE_DIR` (Compose aponta para `/data/uploads`).
- O volume `nova-roupa-data` mantém os arquivos junto com o SQLite.
- Limites multipart: 2 MB por arquivo e 7 MB por requisição.
- O upload valida tipo de conteúdo, quantidade, tamanho e nome de arquivo gerado no servidor.
- O backend não inventa preço: quando `precoBaseKg` está ausente, a UI mostra “Sob consulta”.

## Testes adicionados

- `LoteGestaoControllerTests`: lista, consulta, atualiza e encerra lotes; tenta editar lote finalizado.
- `FotoLoteControllerTests`: upload, leitura pública da foto e rejeição de tipo de arquivo não permitido.

## Comandos de validação

```bash
mvn --batch-mode -Dtest=LoteGestaoControllerTests,FotoLoteControllerTests,LoteConsultaControllerTests test
mvn --batch-mode clean verify
npm --prefix frontend ci
npm --prefix frontend run test -- --watch=false
npm --prefix frontend run build -- --configuration production
docker compose config
docker compose up --build -d
```

Os comandos devem ser executados após aplicar ambos os patches no clone atualizado de `develop`. Não marque resultados como aprovados antes de obter os logs reais.

## Limites deste pacote

O ZIP de backend contém outros módulos (mensagens, feed de notificações e contrapropostas) desenvolvidos sobre uma versão anterior do projeto. Eles não foram copiados em bloco porque o `develop` atual já usa outro fluxo de validação de propostas e eventos de aceite. Substituir esses arquivos antigos removeria comportamento mais recente. Esses módulos exigem adaptação e testes próprios, fora do escopo deste patch focado.
