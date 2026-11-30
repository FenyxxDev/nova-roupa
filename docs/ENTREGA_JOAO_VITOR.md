# Evidências de implementação — João Vitor Gonçalves Ribeiro

**Projeto:** Nova Roupa — Projeto Integrador II (Senac Recife, 2026.2)  
**Escopo:** Issues #62, #67 e #73 da auditoria Week 03.

## Alterações desta entrega

| Issue | Arquivos principais | Resultado implementado |
|---|---|---|
| #46 / #62 | `.github/workflows/ci.yml` | CI para Java 21/Maven e Angular com Node 22.22.3, instalação reproduzível, build e testes unitários; relatórios Maven publicados como artefatos. |
| #51 / #67 | `compose.yaml`, `frontend/nginx.conf`, `frontend/Dockerfile`, `frontend/src/environments/environment*.ts` | Stack com Nginx na porta 80, proxy reverso para `api:8080`, API em profile de demonstração e persistência em volume SQLite/fotos. |
| #57 / #73 | `README.md` | Diagrama Mermaid C4 nível 2 com SPA/Nginx, API, SQLite, filesystem, SMTP e LDAP opcional. |

## Compatibilidade Node.js

O cartão #62 solicita Node 20. Entretanto, o `package-lock.json` entregue declara dependências Angular 22 cujos metadados requerem Node `^22.22.3 || ^24.15.0 || >=26.0.0`. Usar Node 20 faria a CI divergir dos requisitos de execução dos pacotes. A implementação utiliza Node 22.22.3 na CI e na imagem Docker.

## Comandos para validar localmente

```bash
# Frontend
cd frontend
npm ci
npm run build -- --configuration production
npm run test -- --watch=false
cd ..

# Backend
mvn --batch-mode clean verify

# Docker

docker compose config
docker compose up --build -d
docker compose ps
curl --fail http://localhost/healthz
curl --fail http://localhost:8080/actuator/health
```

## Evidências a coletar no GitHub

1. Execução verde dos jobs `Backend • Java 21 / Maven` e `Frontend • Angular / Node.js 22.22.3` na aba **Actions**.
2. Artefato `backend-test-and-coverage-reports` baixado da execução da CI.
3. Pull Request para `develop` com a issue correspondente vinculada e checks concluídos.
4. Configuração dos dois checks como obrigatórios em **Settings → Branches → Branch protection rules**.
5. Saída de `docker compose ps` mostrando os serviços `api`, `frontend` e `mailpit` saudáveis.
6. Frontend aberto em `http://localhost` e chamadas `/api` atendidas pela API através do Nginx.

## Limitações de publicação

O ZIP fornecido não contém diretório `.git` nem histórico remoto. Esta alteração não cria um histórico Git fictício, não publica commits, não abre Pull Request e não altera configurações do GitHub. Para preservar a autoria e o histórico reais, aplique estas mudanças em um clone autenticado do repositório `Joao-R44/roupa-nova` e publique os commits da sua conta.

## Sugestão de commits Conventional Commits

```text
ci(frontend): add Angular build and unit test workflow (#62)
feat(devops): serve Angular through Nginx in Docker Compose (#67)
docs(architecture): add C4 container diagram to README (#73)
```

## Verificações realizadas durante a preparação do pacote

- Sintaxe YAML de `compose.yaml` e `.github/workflows/ci.yml`: validada por parser YAML.
- Sintaxe do Nginx: `nginx -t` executado com sucesso sobre a configuração entregue.
- Sintaxe do script de commits: `bash -n scripts/commit-entrega-joao-vitor.sh` executado com sucesso.
- Build Angular e testes unitários: não executados neste ambiente porque a versão Node disponível era 22.16.0 (inferior ao mínimo exigido pelo Angular 22) e não havia dependências instaladas/cacheadas.
- `mvn clean verify`: não executado porque Maven não está instalado neste ambiente.
- `docker compose up --build`: não executado porque o Docker Engine/CLI não está disponível neste ambiente.

Os três últimos pontos precisam ser confirmados pela CI e por uma máquina com Docker/Maven. Não há alegação de build/testes/Docker aprovados antes dessas execuções.
