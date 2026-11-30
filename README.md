# Nova Roupa

Marketplace circular para reaproveitamento de retalhos têxteis, com SPA Angular e API Spring Boot.

## Arquitetura — C4, nível 2 (containers)

O diagrama abaixo representa os containers executados no ambiente local do Docker Compose e suas integrações externas:

```mermaid
C4Container
    title Nova Roupa — diagrama C4 de containers
    Person(usuario, "Comprador / vendedor", "Acessa o marketplace pelo navegador")
    System_Boundary(nova_roupa, "Plataforma Nova Roupa") {
        Container(frontend, "Frontend", "Angular 22 + Nginx", "Entrega o SPA, roteia as rotas Angular e encaminha /api")
        Container(api, "API REST", "Spring Boot 3.3 / Java 21", "Autenticação, catálogo, lotes, negociações, mensagens e notificações SSE")
        ContainerDb(sqlite, "Banco de dados", "SQLite", "Usuários, lotes, propostas, mensagens e notificações")
        Container(storage, "Armazenamento de fotos", "Filesystem / volume Docker", "Arquivos enviados para os lotes")
        Container(mailpit, "Servidor SMTP local", "Mailpit", "Captura mensagens de e-mail no ambiente de demonstração")
    }
    System_Ext(ldap, "LDAP institucional", "Provedor de identidade externo opcional; exige configuração no perfil prod,ldap")
    Rel(usuario, frontend, "HTTPS/HTTP", "Navegador")
    Rel(frontend, api, "REST e SSE por /api", "Proxy reverso Nginx")
    Rel(api, sqlite, "Lê e grava", "Spring Data JPA / SQLite JDBC")
    Rel(api, storage, "Lê e grava fotos")
    Rel(api, mailpit, "Envia e-mails", "SMTP")
    Rel(api, ldap, "Autentica usuários", "LDAP; quando habilitado")
```

## Subida integrada em um comando

Pré-requisitos: Docker Engine e Docker Compose v2.

```bash
docker compose config
docker compose up --build -d
docker compose ps
```

Acesse:

| Componente | Endereço local |
|---|---|
| Frontend Angular servido pelo Nginx | <http://localhost> |
| API Spring Boot | <http://localhost:8080> |
| Health da API | <http://localhost:8080/actuator/health> |
| OpenAPI / Swagger UI | <http://localhost:8080/swagger-ui.html> |
| Mailpit | <http://localhost:8025> |

O Nginx serve a aplicação Angular na porta 80 e encaminha `/api/` para o serviço `api:8080` na rede interna do Compose. A API e o frontend possuem healthchecks. O banco SQLite e as fotos ficam no volume nomeado `nova-roupa-data`.

Para usar outra porta no host, defina `FRONTEND_PORT`, `API_PORT` ou `MAILPIT_UI_PORT` no ambiente antes de executar o Compose. Exemplo: `FRONTEND_PORT=4200 docker compose up --build -d`.

> **Ambiente de demonstração:** o Compose usa o profile `dev` para disponibilizar os dados e as contas de demonstração. Não use essa configuração como implantação de produção. Produção exige profile e provedor de identidade apropriados, segredo JWT forte e configuração explícita dos serviços.

## Credenciais de demonstração

No profile local `dev`:

| Usuário | Senha | Papel |
|---|---|---|
| `vendedor` | `vendedor-demo-123` | VENDEDOR |
| `comprador` | `comprador-demo-123` | COMPRADOR |
| `admin` | `admin-demo-123` | ADMIN |

## Desenvolvimento local

```bash
# API (Java 21 e Maven)
mvn spring-boot:run

# SPA (Node compatível com a versão Angular do projeto)
cd frontend
npm ci
npm start
```

No desenvolvimento com `ng serve`, o arquivo `proxy.conf.json` encaminha `/api` para `localhost:8080`. No Docker, o mesmo caminho relativo é encaminhado pelo Nginx para o serviço `api`.

A API usa SQLite em `extensao.db` e fotos em `./data/uploads` no perfil `dev` quando executada fora do Docker. Para iniciar sem a seed de demonstração, use `DEMO_SEED_ENABLED=false`.

## APIs principais

- `GET /api/lotes`: catálogo paginado.
- `POST /api/lotes`: publica lote autenticado.
- `POST /api/lotes/{id}/fotos`: upload multipart persistente.
- `GET /api/lotes/meus`, `PUT /api/lotes/{id}`, `PATCH /api/lotes/{id}/encerrar`: gestão própria.
- `POST /api/propostas`, `POST /api/propostas/{id}/contrapropostas`, `PATCH /api/propostas/{id}/status`.
- `GET/POST /api/propostas/{id}/mensagens`: histórico de mensagens entre participantes.
- `GET /api/notificacoes/stream`: SSE em tempo real.
- `GET /api/notificacoes/minhas`, `PATCH /api/notificacoes/{id}/lida`: feed persistente.
- `POST /api/avaliacoes`, `GET /api/avaliacoes/minhas`: avaliações e reputação.

Consulte o [roteiro de apresentação](docs/ROTEIRO_APRESENTACAO.md) e a [arquitetura detalhada](docs/ARQUITETURA.md).

## Qualidade e testes

Na raiz do repositório:

```bash
# Backend: testes, empacotamento e verificação JaCoCo
mvn --batch-mode clean verify

# Frontend: dependências, build de produção e testes unitários
npm --prefix frontend ci
npm --prefix frontend run build -- --configuration production
npm --prefix frontend run test -- --watch=false

# E2E: exige API e frontend já iniciados
E2E_BASE_URL=http://localhost npm --prefix frontend run e2e # stack Docker na porta 80
# Para ng serve local, use E2E_BASE_URL=http://localhost:4200
```

Os relatórios Maven ficam em `target/surefire-reports/` e `target/site/jacoco/`.

## Integração contínua — GitHub Actions

O workflow `.github/workflows/ci.yml` executa o backend com Java 21/Maven e o frontend com Node.js 22.22.3 e npm 11.20.0, `npm ci`, build Angular e testes unitários. Use essas versões também no desenvolvimento local. Ele é acionado em pushes para `main`/`develop`, Pull Requests direcionados a essas branches e manualmente.

**Compatibilidade da versão Node:** a auditoria Week 03 especifica Node 20, mas a versão Angular declarada no lockfile deste repositório exige Node `^22.22.3 || ^24.15.0 || >=26.0.0`. Por esse motivo, a pipeline utiliza Node 22.22.3 para que o build seja compatível com o código e as dependências efetivamente entregues. Consulte a [tabela oficial de compatibilidade do Angular](https://angular.dev/reference/versions). Para tornar a CI obrigatória nos PRs, configure no GitHub os checks `Backend • Java 21 / Maven` e `Frontend • Angular / Node.js 22.22.3` como *required status checks* na proteção da branch `develop`.

## Guia completo de entrega no GitHub

Consulte [ENTREGA_JOAO_VITOR.md](ENTREGA_JOAO_VITOR.md) para o passo a passo de clonagem, branch, cópia dos arquivos, validação, commits, push, Pull Request e evidências para a avaliação.

## Publicação dos commits desta entrega

O ZIP de origem não inclui histórico Git. Para preservar o histórico remoto, faça o clone e crie a branch antes de copiar os arquivos desta entrega:

```bash
git clone https://github.com/Joao-R44/roupa-nova.git
cd roupa-nova
git switch develop
git pull --ff-only origin develop
git switch -c feature/62-67-73-joao-vitor
# Copie os arquivos desta entrega para esta pasta, mantendo o diretório .git.
git config --local user.name "João Vitor Gonçalves Ribeiro"
git config --local user.email "SEU_EMAIL_ASSOCIADO_AO_GITHUB"
bash scripts/commit-entrega-joao-vitor.sh
git push -u origin feature/62-67-73-joao-vitor
```

O script verifica o remote, a branch e o estado do stage antes de criar os três commits. Depois revise os commits e abra um Pull Request de `feature/62-67-73-joao-vitor` para `develop` no GitHub.

## Issues atendidas nesta entrega

- **#46 / #62 — Pipeline CI do Angular:** workflow com jobs independentes de backend e frontend; instala dependências com `npm ci`, compila em modo production e executa os testes unitários Angular.
- **#51 / #67 — Docker Compose integrado:** Nginx serve o Angular na porta 80 e encaminha `/api/` para `api:8080`; API usa SQLite e armazenamento persistente no volume Docker.
- **#57 / #73 — Diagrama arquitetural:** diagrama C4 nível 2 em Mermaid, incluindo SPA/Nginx, API Spring Boot, SQLite, armazenamento de fotos, SMTP local e LDAP externo opcional.
