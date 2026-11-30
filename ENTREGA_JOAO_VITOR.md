# Guia de entrega no GitHub — João Vitor Gonçalves Ribeiro

**Projeto:** Nova Roupa — Projeto Integrador II, Senac Recife 2026.2  
**Demandas individuais:** #62 (CI Angular), #67 (Docker Compose com Nginx) e #73 (diagrama C4 nível 2).

Este guia acompanha o projeto completo. Leia-o antes de publicar. O pacote ZIP contém os arquivos do projeto e as alterações, mas **não contém o diretório `.git`**. Portanto, ele não carrega commits, autenticação, branches, Pull Requests nem histórico do GitHub. Para preservar o repositório verdadeiro da equipe, aplique os arquivos em um clone do repositório remoto, conforme abaixo.

## 1. O que foi preparado

| Issue da auditoria | Entrega no código | Arquivos principais |
|---|---|---|
| #62 — Pipeline CI Angular | Workflow com jobs independentes para backend e frontend. Backend: Java 21/Maven. Frontend: instalação reproduzível, build de produção e testes unitários. Relatórios Maven são publicados como artefato. | `.github/workflows/ci.yml` |
| #67 — Docker Compose com Nginx | Angular compilado em imagem multi-stage Node/Nginx; Nginx serve o SPA na porta 80 e encaminha `/api/` ao serviço `api:8080`; Compose inclui API, frontend e Mailpit, com volume persistente para dados e fotos. | `compose.yaml`, `frontend/Dockerfile`, `frontend/nginx.conf` |
| #73 — Diagrama arquitetural C4 nível 2 | Diagrama Mermaid no README, mostrando SPA/Nginx, API Spring Boot, SQLite, arquivos de fotos, SMTP e LDAP opcional. | `README.md`, `docs/ARQUITETURA.md` |

O projeto também contém `scripts/commit-entrega-joao-vitor.sh`, que cria três commits separados e semânticos depois que os arquivos forem copiados para o clone Git verdadeiro.

### Compatibilidade do Node.js

O cartão da auditoria para a CI cita Node 20. Porém, a versão Angular efetivamente presente no `frontend/package-lock.json` é Angular 22.2.4, cujo requisito declara Node `^22.22.3 || ^24.15.0 || >=26.0.0`. Node 20 não satisfaz esse requisito. Para que o build tenha uma versão compatível com as dependências entregues, o workflow e o Dockerfile usam Node 22.22.3 e npm 11.20.0. Explique essa decisão ao professor e apresente o requisito registrado no lockfile, caso seja questionado.

## 2. Pré-requisitos no Windows

Instale ou confirme estas ferramentas:

- Git for Windows (Git Bash) ou GitHub Desktop;
- Node.js **22.22.3** e npm **11.20.0** (compatíveis com o Angular deste projeto);
- JDK **21**;
- Maven **3.9 ou superior**;
- Docker Desktop com Docker Compose v2.

Abra o Git Bash ou PowerShell e confira:

```bash
 git --version
 node --version
 npm --version
 java -version
 mvn --version
 docker --version
 docker compose version
```

Para a versão usada na CI, `node --version` deve retornar `v22.22.3`; `npm --version` deve retornar `11.20.0`.

## 3. Clonar o repositório verdadeiro e criar sua branch

Abra o Git Bash na pasta em que deseja manter o projeto. Execute:

```bash
git clone https://github.com/Joao-R44/roupa-nova.git
cd roupa-nova
git fetch origin
git switch develop
git pull --ff-only origin develop
git switch -c feature/62-67-73-joao-vitor
```

Se o comando `git switch develop` informar que a branch local ainda não existe, use esta alternativa:

```bash
git switch --track -c develop origin/develop
git pull --ff-only origin develop
git switch -c feature/62-67-73-joao-vitor
```

Configure a autoria local dos commits. Substitua o endereço de exemplo pelo e-mail associado à sua conta GitHub:

```bash
git config --local user.name "João Vitor Gonçalves Ribeiro"
git config --local user.email "SEU_EMAIL_ASSOCIADO_AO_GITHUB"
```

Confira se está na branch correta:

```bash
git branch --show-current
git remote -v
```

A primeira saída deve ser `feature/62-67-73-joao-vitor`; o remoto `origin` deve apontar para `Joao-R44/roupa-nova`.

## 4. Copiar os arquivos deste pacote para o clone

1. Extraia `Nova-Roupa-Entrega-Joao-Vitor.zip` em uma pasta temporária.
2. Abra a pasta extraída `nova-roupa-main`.
3. Copie **o conteúdo inteiro de dentro dela** para a pasta `roupa-nova` criada pelo `git clone` — não copie apenas a pasta externa como uma subpasta.
4. Aceite substituir os arquivos de mesmo nome.
5. Não apague nem substitua a pasta oculta `.git` que pertence ao clone original.
6. Confirme que `roupa-nova` contém, na raiz, `pom.xml`, `compose.yaml`, `README.md`, `src/`, `frontend/`, `.github/` e `scripts/`.

O ZIP de entrega não possui `.git`; ao copiar seu conteúdo para o clone, o histórico remoto e a autenticação permanecem intactos.

## 5. Validar antes de criar commits

Execute os comandos a partir da raiz do clone (`roupa-nova`). Se algum comando falhar, não ignore o erro: guarde a saída para corrigir antes de abrir o Pull Request.

### Frontend Angular

```bash
npm --prefix frontend ci --no-audit --no-fund
npm --prefix frontend run build -- --configuration production
npm --prefix frontend run test -- --watch=false
```

### Backend Spring Boot

```bash
mvn --batch-mode clean verify
```

### Docker Compose integrado

Com o Docker Desktop iniciado:

```bash
docker compose config
docker compose up --build -d
docker compose ps
```

Verifique os endpoints de saúde no PowerShell:

```powershell
curl.exe --fail http://localhost/healthz
curl.exe --fail http://localhost:8080/actuator/health
```

O primeiro deve responder `ok`; o endpoint da API deve retornar JSON indicando estado de saúde. Abra `http://localhost` no navegador para conferir o Angular servido pelo Nginx. Para inspecionar logs:

```bash
docker compose logs --tail=100 frontend api
```

Ao terminar os testes locais, pare os containers:

```bash
docker compose down
```

Não use `docker compose down -v`, pois `-v` remove volumes nomeados e pode apagar os dados persistidos de demonstração.

## 6. Criar os três commits semânticos

Ainda na raiz do clone e na branch `feature/62-67-73-joao-vitor`, execute:

```bash
bash scripts/commit-entrega-joao-vitor.sh
```

O script confere o remoto, a branch, a identidade Git e se não há arquivos previamente staged. Se alguma validação falhar, leia a mensagem apresentada, corrija a condição e execute novamente.

Os commits esperados são separados por responsabilidade:

```text
ci: add Angular build and tests to GitHub Actions (#46, #62)
feat(devops): integrate Angular Nginx with Spring Compose (#51, #67)
docs(architecture): add C4 container diagram to README (#57, #73)
```

Confira o histórico e os arquivos pendentes:

```bash
git --no-pager log -3 --oneline
git status
```

Se os três commits aparecerem, revise-os antes de publicar. `git status` deve mostrar apenas arquivos que ainda não foram incluídos intencionalmente; o ideal é que a árvore esteja limpa.

## 7. Enviar a branch para o GitHub

Publique sua branch:

```bash
git push -u origin feature/62-67-73-joao-vitor
```

Se o Git solicitar autenticação, conclua o login no navegador ou pelo mecanismo de autenticação do GitHub configurado no computador. Não compartilhe senha, token ou chave privada no chat.

## 8. Abrir o Pull Request

No GitHub:

1. Abra o repositório `Joao-R44/roupa-nova`.
2. Entre em **Pull requests** e selecione **New pull request**.
3. Em **base**, selecione `develop`.
4. Em **compare**, selecione `feature/62-67-73-joao-vitor`.
5. Confira a lista de arquivos e os commits.
6. Use o título e a descrição sugeridos abaixo.
7. Crie o Pull Request e acompanhe os checks na aba **Checks**.

**Título sugerido**

```text
feat(devops): concluir CI Angular, Docker integrado e diagrama C4
```

**Descrição sugerida**

```markdown
## Entregas individuais — João Vitor Gonçalves Ribeiro

- [x] Issue #62: workflow CI para backend e Angular, com build e testes.
- [x] Issue #67: Docker Compose com Angular servido por Nginx e proxy para Spring Boot.
- [x] Issue #73: diagrama C4 nível 2 documentado em Mermaid.

## Validações

- [ ] Backend: `mvn --batch-mode clean verify`
- [ ] Frontend: `npm ci`, build de produção e testes unitários
- [ ] Docker: `docker compose config` e `docker compose up --build -d`
- [ ] Frontend e API verificados por HTTP

Closes #62
Closes #67
Closes #73
```

Marque como concluída apenas a validação que você realmente executou com sucesso. Se algum check da CI falhar, abra os detalhes do job, corrija o erro na mesma branch, faça novo commit e push; o GitHub atualizará o Pull Request.

Não faça merge por conta própria se o repositório exigir revisão ou aprovação de outro integrante. Siga as regras da equipe e do professor.

## 9. Evidências para apresentar ao professor

Reúna capturas de tela ou links que mostrem:

1. A branch `feature/62-67-73-joao-vitor` no GitHub.
2. Os três commits no histórico do repositório.
3. O Pull Request com destino `develop` e as Issues #62, #67 e #73 vinculadas.
4. A aba **Checks** com os jobs de backend e frontend concluídos com sucesso.
5. O artefato `backend-test-and-coverage-reports` baixado da execução da CI, se o job o gerar.
6. O resultado de `docker compose ps` com os serviços em execução e os endpoints `/healthz` e `/actuator/health` respondendo.
7. O README exibindo o diagrama Mermaid C4.

Para tornar os checks obrigatórios em Pull Requests, alguém com permissão de administração deve acessar **Settings → Branches** (ou as regras de regras de branch do repositório), editar a proteção de `develop` e marcar os checks da CI como obrigatórios. Os nomes dos checks só aparecem para seleção depois que o workflow executar ao menos uma vez. Se você não tiver permissão de administrador, solicite isso ao responsável pelo repositório.

## 10. Problemas comuns

- **`npm ci` falha por versão de Node:** confira `node --version`; use Node 22.22.3 conforme o lockfile e o workflow.
- **`mvn` não é reconhecido:** instale Maven 3.9+ e confirme que o executável está no `PATH`.
- **Docker não conecta ao daemon:** abra o Docker Desktop e aguarde o Engine ficar pronto.
- **Script diz que o remoto está incorreto:** confira `git remote -v`; não altere para outro repositório sem confirmar com a equipe.
- **Script diz que a branch está incorreta:** use `git branch --show-current` e volte para `feature/62-67-73-joao-vitor`.
- **Push recusado:** confirme sua autenticação e se você tem permissão de escrita; não force push em branches compartilhadas.
- **CI vermelha:** abra o job com falha, leia o primeiro erro real nos logs, corrija localmente e repita os testes antes de enviar outro commit.

## 11. Transparência sobre os testes deste pacote

Durante a preparação do pacote foram verificadas a sintaxe YAML dos arquivos de CI/Compose, a configuração Nginx e a sintaxe do script de commits. Neste ambiente de preparação não foi possível executar a build/testes Angular, `mvn clean verify` ou `docker compose up --build`, pois faltavam a versão de Node compatível com o projeto, Maven e Docker Engine. Portanto, essas validações ainda precisam ser executadas localmente ou pela CI do GitHub. O pacote não declara esses testes como aprovados.
