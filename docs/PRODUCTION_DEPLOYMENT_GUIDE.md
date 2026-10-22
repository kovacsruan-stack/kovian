# KOVIAN SaaS — Guia Definitivo de Publicação em Produção

**Versão:** 1.0.0  
**Data:** Outubro de 2026  
**Repositório:** `D:\GitHub\kovian-main`

---

## 1. Visão Geral da Arquitetura de Produção

O KOVIAN SaaS foi projetado para operar com desacoplamento estrito entre camadas:

```
[ Usuários Web / Celulares / Tablets ]
                  │
                  ▼ HTTPS
     ┌────────────────────────┐
     │  Frontend SPA (React)  │  -> Cloudflare Pages / Vercel / Firebase Hosting
     │  (Vite + TypeScript)   │     Domínio: https://app.kovian.com.br
     └────────────────────────┘
                  │
                  ▼ Chamadas REST (JSON / HTTPS com CORS restrito)
     ┌────────────────────────┐
     │   Backend API Java 21  │  -> Google Cloud Run / Render Web Service
     │   (Spring Boot 3.5)    │     Domínio: https://api.kovian.com.br
     └────────────────────────┘
         │          │         │
         │          │         └─► [ Google AI Studio / Gemini API ] (Server-side)
         │          │             Chave: GEMINI_API_KEY (Modelo padrão: gemini-3.8-flash (confirmar disponibilidade no projeto Google antes de ativar))
         │          │
         │          └─► [ Resend API ] (E-mails Transacionais)
         │                Chave: RESEND_API_KEY (Domínio verificado)
         │
         ▼ Conexão JDBC Pool HikariCP (SSL Obrigatório)
     ┌────────────────────────┐
     │ PostgreSQL 16 Gerenc.  │  -> Render PG / Google Cloud SQL / Supabase
     │ (28 Migrações Flyway)  │     Tabelas multi-tenant com constraints
     └────────────────────────┘
```

---

## 2. Opção A: Publicação no Render (Recomendada para Lançamento Rápido)

O repositório já inclui o arquivo [`render.yaml`](file:///D:/GitHub/kovian-main/render.yaml) (Blueprint de Infraestrutura).

### Passo a Passo no Render:
1. Crie uma conta no [Render](https://render.com/).
2. Conecte seu repositório Git (`kovian-main`).
3. No menu principal, clique em **Blueprints** -> **New Blueprint Instance**.
4. O Render detectará automaticamente o arquivo `render.yaml` e provisionará:
   - **Banco de Dados**: `kovian-postgres` (PostgreSQL 16 Gerenciado).
   - **Backend Web Service**: `kovian-api` (Docker a partir de `apps/api/Dockerfile`).
5. Configure as variáveis de ambiente no painel do Web Service:
   - `KOVIAN_CORS_ALLOWED_ORIGINS`: origem HTTPS exata do frontend (sem caminho ou barra final).
   - `KOVIAN_OIDC_ISSUER_URI`: issuer exato do provedor OIDC escolhido. Se ficar vazio, a API mantém as rotas protegidas em modo fail-closed.
   - `KOVIAN_API_AUDIENCE`: audience esperada no claim `aud`; confirme o valor no token emitido antes de ativar o serviço. Não use `authenticated` automaticamente: isso depende do provedor.
   - `GEMINI_API_KEY`: Sua chave obtida no [Google AI Studio](https://aistudio.google.com/).
   - `KOVIAN_GEMINI_ENABLED`: Mude para `true` para ativar o assistente.
   - `KOVIAN_PLATFORM_ADMIN_ALLOWED_EMAILS`: `kovacsruan@gmail.com`.
6. O Render inicializará o contêiner e executará automaticamente as 28 migrações do Flyway.
7. O endpoint de saúde responderá em `https://kovian-api.onrender.com/api/health/ready`.

---

## 3. Opção B: Publicação no Google Cloud Run (Ecosistema Google)

O repositório inclui a especificação Knative em [`cloudrun-service.yaml`](file:///D:/GitHub/kovian-main/cloudrun-service.yaml).

### Passo a Passo no Google Cloud:
1. Compile e envie a imagem Docker para o Artifact Registry do GCP:
   ```bash
   gcloud builds submit apps/api --tag gcr.io/$PROJECT_ID/kovian-api:latest
   ```
2. Provisione uma instância do Cloud SQL para PostgreSQL 16 (ou utilize Supabase/Neon externo).
3. Armazene as senhas no Google Secret Manager:
   ```bash
   gcloud secrets create kovian-db-password --data-file=<(echo -n "SUA_SENHA")
   gcloud secrets create gemini-api-key --data-file=<(echo -n "SUA_CHAVE_GEMINI")
   ```
4. Aplique a configuração do serviço Cloud Run:
   ```bash
   gcloud run services replace cloudrun-service.yaml --region us-central1
   ```
5. Permita tráfego público não autenticado para o endpoint da API:
   ```bash
   gcloud run services add-iam-policy-binding kovian-api \
     --member="allUsers" \
     --role="roles/run.invoker" \
     --region us-central1
   ```

---

## 4. Publicação do Frontend (Vercel ou Cloudflare Pages)

1. Conecte o repositório no **Vercel** ou **Cloudflare Pages**.
2. Configure as opções de Build:
   - **Framework Preset**: Vite
   - **Build Command**: `npm run build`
   - **Output Directory**: `dist`
3. Configure as Variáveis de Ambiente no painel do frontend:
   - `VITE_KOVIAN_API_BASE_URL`: URL HTTPS pública da API.
   - `VITE_KOVIAN_OIDC_AUTHORITY`: issuer/authority do provedor OIDC atualmente adotado pelo projeto.
   - `VITE_KOVIAN_OIDC_CLIENT_ID`: identificador do cliente SPA registrado no provedor (não é um client secret).
   - `VITE_KOVIAN_OIDC_REDIRECT_URI` (opcional): callback exato; por padrão, `<frontend-origin>/auth/callback`.
   - `VITE_KOVIAN_OIDC_POST_LOGOUT_REDIRECT_URI` (opcional): retorno após logout; por padrão, a origem do frontend.
4. No painel do provedor OIDC, registre o callback HTTPS exato e a URL de retorno após logout para cada domínio de produção/preview autorizado. Confirme também que o issuer/audience configurados na API validam os tokens emitidos por esse mesmo provedor.
5. Execute o Deploy e teste login, callback, recarga da página, expiração/logout e acesso a um workspace autorizado. Não preencha esses valores com placeholders nem habilite modo demo em produção. A integração Supabase descrita separadamente ainda exige migração do frontend e não substitui automaticamente a configuração OIDC atual.
6. Para roteamento SPA (garantir que URLs diretas como `/#faq`, `/login`, `/admin` funcionem), o Vite e o Vercel utilizam por padrão a reescrita de rotas para `/index.html`.

---

## 5. Provisionamento do Primeiro Administrador Global

Após subir o backend e o frontend:
1. Acesse `https://app.kovian.com.br/admin/login` (ou a URL equivalente do seu frontend).
2. O sistema consultará `GET /api/admin/auth/status` e identificará que o banco está pronto para o primeiro acesso.
3. Se você definiu `KOVIAN_PLATFORM_ADMIN_BOOTSTRAP_TOKEN` no backend, utilize-o junto com o e-mail pré-autorizado `kovacsruan@gmail.com`.
4. Defina sua senha definitiva. O backend gravará o hash seguro com BCrypt (custo 12) na tabela `platform_admins` e emitirá um token de sessão SHA-256 com rate-limiting no IP.
5. A partir desse momento, o bootstrap inicial é desativado porque já existe um administrador. Remova/rotacione o segredo de bootstrap no provedor de hospedagem e confirme que o login normal funciona.

---

## 6. Procedimento de Backup e Recuperação em Produção

- O script de backup [`scripts/backup-kovian-postgres.ps1`](file:///D:/GitHub/kovian-main/scripts/backup-kovian-postgres.ps1) gera dumps compactados em formato customizado do PostgreSQL (`pg_dump -Fc`), gerando um manifesto SHA-256 de integridade.
- O script de teste de restauração [`scripts/verify-kovian-postgres-backup.ps1`](file:///D:/GitHub/kovian-main/scripts/verify-kovian-postgres-backup.ps1) pode ser executado periodicamente para validar que os backups são restauráveis em contêineres limpos descartáveis.


## 7. Portões obrigatórios antes de abrir vendas

Não considere o produto pronto para produção apenas porque compila ou os testes unitários passam. Antes de divulgar o endereço ao público, confirme cada item abaixo no ambiente real:

- [ ] Frontend e API publicados com HTTPS e domínios corretos; SPA abre diretamente as rotas públicas e /admin/login.
- [ ] PostgreSQL gerenciado com TLS, migrações Flyway aplicadas e credenciais de produção armazenadas como secrets.
- [ ] KOVIAN_CORS_ALLOWED_ORIGINS contém somente as origens definitivas; KOVIAN_GEOIP_TRUST_PROXY_HEADERS só é habilitado atrás de proxy confiável.
- [ ] Primeiro administrador provisionado com token temporário; token removido/rotacionado e login testado.
- [ ] Teste de isolamento multi-tenant feito com duas contas reais de teste, incluindo IDs de recursos de outro tenant.
- [ ] Fluxos de cadastro, recuperação de acesso, e-mail transacional e sessão verificados no ambiente publicado.
- [ ] Stripe test mode validado de ponta a ponta: checkout, webhook assinado, cancelamento, reenvio de webhook e idempotência. Só então avaliar ativação de cobrança real.
- [ ] Gemini permanece desativado até validar modelo habilitado para a conta, limites/custos, privacidade dos dados enviados e aprovação humana dos rascunhos.
- [ ] Backup executado e restauração comprovada em banco descartável; política de retenção e acesso definida.
- [ ] Alertas, logs sem segredos/dados sensíveis, limites de taxa, política de privacidade, termos e canal de suporte definidos.
- [ ] Teste de fumaça após deploy e plano de rollback documentado.

### Estado de validação local

Em 18/10/2026, no checkout local D:\GitHub\kovian-main, foram executados com sucesso npm test (175 testes), npm run lint, npm run build, git diff --check e apps\api\mvnw.cmd -f apps\api\pom.xml test -DskipITs (177 testes de backend, sem falhas). Esses resultados validam o checkout local, não substituem teste em infraestrutura de produção nem confirmam que provedores externos estão configurados. A verificação de integração com PostgreSQL 16 é executada separadamente pelo script scripts/run-postgres-integration.ps1.
