# Convites seguros de equipe

## Escopo

A API e o workspace agora suportam convite por tenant com token de uso único, expiração de sete dias, revogação e vínculo à identidade OIDC autenticada. A entrega automática por e-mail ainda não está conectada; o OWNER/ADMIN deve enviar o token por um canal confiável.

## Fluxo

1. OWNER ou ADMIN cria convite em `POST /api/tenants/{tenantSlug}/team/invitations` com `email` e papel `MANAGER`, `STAFF` ou `VIEWER`.
2. A resposta de criação inclui `invitationToken` uma única vez. O banco guarda somente o SHA-256 do token. Não registre o token em logs nem o compartilhe em canais públicos.
3. O destinatário entra pelo provedor OIDC com o e-mail verificado que recebeu o convite, cola o token no painel e aceita.
4. A API valida token, expiração, estado, e-mail verificado, emissor/subject validados pelo resource server e vínculos de identidade existentes. A associação fica ativa dentro do tenant do convite; o usuário não escolhe nem envia um tenant para o endpoint de resgate.
5. OWNER/ADMIN pode consultar convites com `GET /api/tenants/{tenantSlug}/team/invitations` ou revogar convite pendente com `DELETE /api/tenants/{tenantSlug}/team/invitations/{invitationId}`.

## Segurança e limites

- Não é possível atribuir OWNER ou ADMIN por convite. A elevação de privilégio deve permanecer um processo separado, auditado e explicitamente autorizado.
- E-mail não verificado, identidade OIDC já vinculada a outra conta, conta suspensa, token inválido, token expirado, convite revogado/aceito e associação preexistente são recusados.
- Os tokens são aleatórios, não são armazenados em texto puro e são retornados apenas na resposta inicial de criação.
- Convites, aceitação e revogação geram eventos de auditoria sem incluir o token.
- A migração V17 cria a tabela e as restrições de unicidade de convites pendentes.
- Ainda não há envio automático de e-mail, reenvio seguro de token perdido, provisionamento SCIM nem fluxo de transferência de propriedade. Se um token se perder, revogue o convite pendente e crie outro.
- O resource server precisa continuar validando issuer e audience; o fluxo não deve ser usado com JWTs aceitos sem essas validações.

## Exemplos

Criar convite (com access token válido de OWNER/ADMIN):

```http
POST /api/tenants/minha-empresa/team/invitations
Authorization: Bearer <access-token>
Content-Type: application/json

{"email":"integrante@empresa.com","role":"STAFF"}
```

Aceitar convite após autenticação OIDC com e-mail verificado:

```http
POST /api/team/invitations/redeem
Authorization: Bearer <access-token>
Content-Type: application/json

{"invitationToken":"<token-de-uso-unico>"}
```

O token deve ser tratado como credencial temporária. Nunca o inclua em tickets, logs, telemetria ou capturas de tela.
