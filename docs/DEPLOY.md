# Guia de Deploy Gratuito em Produção — Nova Roupa

Este projeto já está 100% pré-configurado para subir na internet de graça em menos de 5 minutos usando **Render** (Backend Spring Boot + Docker) e **Vercel** (Frontend Angular), com pagamentos **Pix reais via Mercado Pago**.

---

## Passo 1 — Obter o Token Real do Mercado Pago (2 minutos)

1. Acesse [Mercado Pago Developers](https://www.mercadopago.com.br/developers/panel/app) e faça login com sua conta Mercado Pago.
2. Clique em **Criar aplicação**:
   - Nome: `Nova Roupa`
   - Produto: **Pagamentos online** -> **Checkout Transparente**
3. No menu lateral, clique em **Credenciais de teste** (para testar sem dinheiro real) ou **Credenciais de produção** (para receber Pix real na sua conta).
4. Copie o valor do campo **Access Token** (começa com `TEST-...` ou `APP_USR-...`).

---

## Passo 2 — Publicar o Backend no Render (Grátis)

1. Acesse [dashboard.render.com](https://dashboard.render.com) e entre com sua conta do **GitHub**.
2. Clique em **New +** -> **Blueprint**.
3. Selecione o repositório **`FenyxxDev/nova-roupa`**.
4. O Render vai ler automaticamente o arquivo `render.yaml` na raiz do repositório.
5. Preencha o campo `MERCADO_PAGO_ACCESS_TOKEN` com o token copiado no Passo 1 (se deixar vazio, o sistema roda automaticamente em modo `SANDBOX_PIX`).
6. Clique em **Apply**. Em poucos minutos a API estará online em `https://nova-roupa-api.onrender.com`.

*(Opcional: para e-mails reais de recuperação de senha e aceite, preencha `MAIL_HOST`, `MAIL_USERNAME` e `MAIL_PASSWORD` com uma conta gratuita do [Resend](https://resend.com) ou [Brevo](https://brevo.com)).*

---

## Passo 3 — Publicar o Frontend na Vercel (Grátis)

1. Acesse [vercel.com/new](https://vercel.com/new) e entre com sua conta do **GitHub**.
2. Importe o repositório **`FenyxxDev/nova-roupa`**.
3. Em **Root Directory**, clique em **Edit** e selecione a pasta **`frontend`**.
4. Clique em **Deploy**.
5. A Vercel usará automaticamente o `frontend/vercel.json` para servir o Angular e redirecionar `/api/*` para a sua API no Render.

> **Importante:** Após o deploy na Vercel, copie o domínio gerado (ex.: `https://nova-roupa-xxx.vercel.app`) e atualize as variáveis `CORS_ALLOWED_ORIGINS` e `FRONTEND_URL` no painel do Render.

---

## Passo 4 — Ativar o Webhook do Mercado Pago (Confirmação Automática)

1. No painel do Mercado Pago Developers, abra sua aplicação e vá em **Webhooks**.
2. Em **URL de produção/teste**, cole:
   ```text
   https://nova-roupa-api.onrender.com/api/pagamentos/webhook
   ```
3. Marque o evento **`Pagamentos` (`payment`)** e salve.
4. (Opcional recomendado) Copie o **Secret** gerado no webhook e configure a variável `MERCADO_PAGO_WEBHOOK_SECRET` no Render para ativação da assinatura criptográfica HMAC-SHA256 (`x-signature`).
5. A partir desse momento, sempre que um comprador pagar o QR Code Pix, o Mercado Pago avisa sua API instantaneamente e conclui a negociação automaticamente!

---

## Passo 5 — Banco de Dados: SQLite vs PostgreSQL (Escala)

- **Modo Padrão (SQLite)**: Por padrão, a aplicação roda com banco SQLite embutido (`SPRING_DATASOURCE_URL=jdbc:sqlite:/data/nova-roupa.db`), ideal para testes ou instâncias com disco persistente.
- **Modo Produção em Nuvem (PostgreSQL)**: No Render, Supabase, Neon ou Railway, crie uma base PostgreSQL gratuita e configure as variáveis de ambiente do serviço:
  ```env
  SPRING_DATASOURCE_URL=jdbc:postgresql://host:5432/nomedobanco
  SPRING_DATASOURCE_DRIVER=org.postgresql.Driver
  SPRING_DATASOURCE_USERNAME=seu_usuario
  SPRING_DATASOURCE_PASSWORD=sua_senha
  JPA_DATABASE_PLATFORM=org.hibernate.dialect.PostgreSQLDialect
  ```
  O driver PostgreSQL já vem embutido no projeto e o Hibernate executará as migrações automáticas de schema.
