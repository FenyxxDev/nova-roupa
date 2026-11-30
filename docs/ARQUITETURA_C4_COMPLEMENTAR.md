# Arquitetura C4 — complemento operacional

O diagrama abaixo atualiza a visão de containers para incluir gestão do vendedor, preço público, upload de fotos e verificações de saúde.

```mermaid
C4Container
    title Nova Roupa — Containers e integrações
    Person(artesao, "Artesão / comprador", "Consulta lotes, envia propostas e acompanha negociações")
    Person(vendedor, "Vendedor / confecção", "Publica, atualiza e encerra lotes; envia fotos")
    System_Boundary(app, "Nova Roupa") {
        Container(browser, "Angular SPA", "Angular 22 / TypeScript", "Catálogo, perfil, propostas e gestão de lotes")
        Container(nginx, "Nginx", "Nginx Alpine", "Serve os assets, aplica headers e encaminha /api")
        Container(api, "API REST", "Spring Boot 3 / Java 21", "Autenticação JWT/LDAP, catálogo, preço/kg, gestão de lotes, upload e propostas")
        ContainerDb(sqlite, "SQLite", "SQLite", "Usuários, lotes, preços, propostas e avaliações")
        Container(storage, "Volume de imagens", "Filesystem /data/uploads", "Imagens JPEG, PNG e WebP validadas, com nomes UUID")
    }
    System_Ext(ldap, "Diretório LDAP", "Autenticação institucional opcional")
    System_Ext(smtp, "Servidor SMTP", "Notificações por e-mail")
    Rel(artesao, browser, "Utiliza", "HTTPS")
    Rel(vendedor, browser, "Gerencia lotes", "HTTPS")
    Rel(browser, nginx, "Carrega SPA e chama /api", "HTTP(S)")
    Rel(nginx, api, "Proxy reverso /api", "HTTP na rede Docker")
    Rel(api, sqlite, "Lê e grava dados", "JPA/JDBC")
    Rel(api, storage, "Persiste e lê fotografias", "Filesystem")
    Rel(api, ldap, "Autentica quando profile ldap está ativo", "LDAP/LDAPS")
    Rel(api, smtp, "Envia notificações assíncronas", "SMTP")
```

## Observabilidade e disponibilidade

- API: `GET /actuator/health` e `GET /actuator/health/readiness`; o container só fica saudável quando a readiness responde.
- Frontend: `GET /healthz`; o Nginx responde localmente sem depender do backend.
- Compose: o frontend aguarda a API ficar saudável antes de iniciar.
- Os healthchecks são probes de disponibilidade, não substituem logs, métricas históricas, alertas ou tracing distribuído.

## Segurança relevante

- Rotas de gestão exigem papel adequado e verificam a propriedade do lote.
- Upload limita quantidade, tamanho e formatos, confere a assinatura dos bytes e gera nomes aleatórios.
- O diretório de upload fica em volume persistente e não é exposto como diretório estático do Nginx.
- CORS permite apenas origens explícitas; segredos devem vir de Secrets/variáveis do ambiente, nunca do Git.
