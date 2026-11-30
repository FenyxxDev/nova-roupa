# Plano de testes da contribuição complementar

## Testes automatizados

- `LoteConsultaControllerTests`: preço-base presente e nulo na consulta pública.
- `LoteGestaoControllerTests`: listar, consultar, editar, encerrar, bloquear comprador e validar paginação.
- `FotoLoteControllerTests`: upload e leitura, proteção por papel, quantidade máxima, tamanho, MIME, assinatura de bytes e nome de arquivo.
- `HealthReadinessControllerTests`: readiness público.
- Angular `catalogo.spec.ts`: exibição de preço real ou “Sob consulta”.
- Angular `lote-cadastro.spec.ts`: cadastro, upload posterior e retry sem recriar o lote.
- Angular `lote-retalho.service.spec.ts`: multipart com `FormData` e boundary gerido pelo navegador.

## Validação integrada no CI

O job `compose-smoke` constrói e inicia a aplicação com Compose, aguarda os healthchecks e confirma: API readiness, endpoint `/healthz` do Nginx, carregamento do `index.html` e proxy `/api/lotes` através do frontend. Os logs são anexados à execução quando o job falha.

## Execução local

```bash
npm --prefix frontend ci
npm --prefix frontend run test -- --watch=false
npm --prefix frontend run build -- --configuration production
mvn --batch-mode -Dtest=LoteConsultaControllerTests,LoteGestaoControllerTests,FotoLoteControllerTests,HealthReadinessControllerTests test
mvn --batch-mode clean verify
docker compose config --quiet
docker compose up --build -d --wait
curl --fail http://localhost:8080/actuator/health/readiness
curl --fail http://localhost:4200/healthz
curl --fail 'http://localhost:4200/api/lotes?page=0&size=1'
docker compose down --volumes
```

## O que estes checks não provam

Os healthchecks confirmam disponibilidade no momento do teste; não substituem monitoramento histórico, alertas, métricas ou tracing. A proteção de branches ainda precisa ser ativada por um administrador nas configurações do repositório.
