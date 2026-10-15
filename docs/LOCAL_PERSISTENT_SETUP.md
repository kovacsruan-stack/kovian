# KOVIAN — primeiro acesso local persistente (Windows)

## Estratégia

A abordagem de certificado PEM/PFX manual foi abandonada. A stack dedicada usa **Caddy como proxy HTTPS com CA local automática**. O Keycloak atende HTTP somente na rede privada do Docker; a porta HTTP do Keycloak não é publicada no Windows. A CA e os certificados do Caddy ficam em volumes persistentes. Referência: https://caddyserver.com/docs/automatic-https

A configuração reúne PostgreSQL, Keycloak, API Java, frontend web e Caddy em uma stack isolada da E2E. Não compartilha banco ou volumes com o ambiente descartável.

## Arquitetura configurada

- `postgres`: banco persistente do Kovian; porta de host `127.0.0.1:5434`.
- `keycloak-db`: banco persistente exclusivo do Keycloak, sem porta de host.
- `keycloak`: HTTP 8080 somente dentro da rede Docker.
- `api`: API Java com URL do banco persistente e issuer OIDC configurados; sem porta publicada no host.
- `web`: build do frontend com API same-origin em `/api` e OIDC usando o endpoint HTTPS.
- `caddy`: único ponto de entrada publicado, vinculado a `192.168.1.5:8444`; encaminha rotas OIDC/admin ao Keycloak, `/api/*` à API e as demais rotas ao frontend.
- Volumes dedicados para os bancos e armazenamento da CA/certificados do Caddy.

O cliente OIDC `kovian-web` foi ajustado para o callback `https://192.168.1.5:8444/auth/callback`, no mesmo host/porta do portal.

## Validação executada

Comando executado na raiz do projeto:

```powershell
docker compose --env-file .env.kovian-local -f docker-compose.local-persistent.yml config --quiet
```

Resultado: `COMPOSE_CONFIG_VALID`. Isso valida a configuração do Compose, mas **não** constrói imagens, inicia contêineres, testa o proxy, valida autenticação ou cria conta.

## Bloqueios obrigatórios antes da inicialização

1. Confirmar que o endereço LAN do PC ainda é `192.168.1.5` e que a porta 8444 está livre.
2. Preparar a confiança da CA local do Caddy no Windows e no iPhone. O iPhone não confiará automaticamente na CA local; instalar o certificado raiz e habilitar confiança total é uma etapa manual do dispositivo. Nunca desativar validação TLS.
3. A API Java precisa confiar na CA usada pelo endpoint OIDC. O truststore da JVM ainda não foi criado/configurado; portanto, a integração OIDC da API ainda não está validada.
4. Validar os paths do Caddy para Keycloak, API e frontend e testar os health endpoints depois da inicialização.
5. Confirmar que os arquivos de configuração do app usam as variáveis OIDC esperadas; construir e testar o frontend e a API antes de login real.
6. SMTP ainda não está configurado; não depender de e-mail de verificação ou recuperação.
7. Só depois de cumprir esses passos iniciar a stack dedicada. Não executar `down -v`, não remover volumes e não alterar/recriar a stack E2E.

## Primeiro proprietário

Depois de iniciar e validar HTTPS e autenticação, criar manualmente `kovacsruan@gmail.com` no realm `kovian`, com senha temporária e troca obrigatória no primeiro acesso. Não reutilizar `e2e-owner` nem banco descartável. A conta administrativa do console Keycloak é separada da conta de proprietário do Kovian. A associação OWNER do workspace deve ser concedida pelo onboarding autenticado e validada contra a identidade OIDC.

## Testes de aceitação pendentes

- Confiança TLS no PC e iPhone e acesso HTTPS sem alertas.
- Login OIDC real e retorno pelo callback.
- API validando issuer e audience `kovian-api` com confiança TLS real.
- Criação e persistência do workspace do proprietário.
- Isolamento entre tenants.
- Fluxo cliente → serviço → disponibilidade → agendamento persistido e recarregado.
- Backup e restauração isolada dos bancos persistentes.
- Configuração de SMTP para verificação e recuperação de senha.

**Estado em 2026-10-15:** Compose, Caddyfile, realm e documentação atualizados. A validação sintática do Compose passou. Nenhum contêiner novo foi iniciado; nenhum serviço existente foi reiniciado; nenhum usuário real foi criado; nenhum login foi realizado. O primeiro acesso permanente ainda não está pronto.
