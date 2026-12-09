# Provisionamento seguro do primeiro administrador

Este procedimento substitui a antiga criação de usuário administrativo com identidade e hash de senha fixos no repositório.

## Pré-requisitos

1. Cadastre a conta pela aplicação usando um endereço de e-mail controlado pelo responsável.
2. Conclua a verificação do e-mail. O cadastro normal cria a função `CLIENT`; o acesso administrativo é concedido separadamente.
3. Tenha acesso autorizado ao banco PostgreSQL de produção por uma sessão administrativa segura.

## Conceder a função ADMIN

Execute o script interativo usando o cliente oficial `psql`:

```bash
psql "$DATABASE_URL" -v ON_ERROR_STOP=1 -f scripts/provision-admin.psql
```

O script solicita o e-mail da conta já existente e habilitada. Ele cria a função `ADMIN` caso ainda não exista e associa a função à conta informada. Não cria usuário, não define senha e não contém credenciais.

Confirme a mensagem final do script e valide o acesso administrativo por um fluxo autenticado. Não conceda a função a contas não verificadas ou compartilhadas.

## Segurança e histórico

- Não adicione e-mails pessoais, senhas, hashes de senha, tokens ou URLs com credenciais a scripts SQL.
- Não execute este arquivo como inicialização automática do Spring Boot; ele usa comandos interativos específicos do cliente `psql`.
- O arquivo anterior continha uma identidade e um hash fixos. A remoção do arquivo da versão atual não apaga o commit histórico que o introduziu. Se a conta associada já foi utilizada, redefina sua senha e revise sessões ativas.
- Antes de qualquer publicação pública, conclua a limpeza de histórico Git e valide que nenhuma cópia/artefato antigo permanece distribuído.
