# KOVIAN 2.0 — Habilitação do Auto Update Desktop

**Estado em 08/11/2026:** o cliente nativo e a geração de pacotes assinados estão implementados; a distribuição remota ainda não está ativada. `PRIVATE_FIRST_INSTALL` permanece como padrão seguro.

## Perfis de build

| Perfil | Comando | Resultado |
|---|---|---|
| Instalação privada | `npm run build:windows:installer` | MSI/NSIS sem endpoint ou chave de updater. |
| Atualização BETA | `npm run build:windows:auto-update` | MSI/NSIS + ZIPs e assinaturas Minisign; exige configuração real. |

## Provisionamento no GitHub Actions

Em **Settings → Secrets and variables → Actions**, configurar:

**Secrets**
- `TAURI_SIGNING_PRIVATE_KEY`: chave privada Minisign gerada pelo utilitário oficial do Tauri. Nunca versionar.
- `TAURI_SIGNING_PRIVATE_KEY_PASSWORD`: somente quando a chave estiver protegida por senha.

**Variables**
- `KOVIAN_UPDATER_PUBLIC_KEY`: chave pública Minisign correspondente.
- `KOVIAN_UPDATER_ENDPOINT`: endpoint HTTPS abaixo, sem domínio fictício:

```text
https://<ORIGEM-PUBLICA-HTTPS>/api/updates/tauri/{{target}}-{{arch}}/{{current_version}}/latest.json
```

Para o backend atual, `{{target}}-{{arch}}` identifica `windows-x86_64`. O endpoint deve responder `204 No Content` sem atualização ou `200 OK` com o manifesto Tauri (`version`, `notes`, `pub_date` e `platforms.windows-x86_64`).

## Provisionamento do backend

- `KOVIAN_UPDATER_PUBLIC_KEY`: chave pública Minisign correspondente.
- `KOVIAN_UPDATER_ENDPOINT`: endpoint HTTPS público usado pelo estado exibido na interface.
- `KOVIAN_UPDATER_PUBLIC_URL`: origem HTTPS do backend, sem caminho. Mapeia para `kovian.updater.public-url` e gera URLs absolutas dos downloads.
- `KOVIAN_UPDATER_STORAGE_ROOT`: opcional; raiz local dos artefatos (`kovian.updater.storage.root`).

O armazenamento atual valida arquivos locais sob a raiz configurada. Não presumir que um bucket externo já esteja integrado.

## Publicação da release

1. Executar o workflow `Windows Desktop Build` com `profile=AUTO_UPDATE` e `channel=BETA`, ou usar o comando local após provisionar as variáveis e o secret.
2. Baixar os artefatos `.zip` e seus pares `.zip.sig`. MSI/EXE sozinhos não são o payload do updater Tauri.
3. Cadastrar no Update Center a release para `windows-x64`, com o componente `tauri-updater`, caminho local do arquivo, tamanho, SHA-256 e conteúdo integral da assinatura Minisign.
4. Aprovar e publicar a release no canal `BETA`. O backend só anuncia releases publicadas, compatíveis e com assinatura Minisign válida.
5. Testar em VM Windows x64 com versão anterior: detecção, download, validação, aprovação, instalação, reinício e confirmação da versão.

O workflow gera e disponibiliza artefatos; não publica sozinho a release no Update Center nem envia arquivos ao servidor. Por isso, o passo falso de geração de `latest.json` foi removido. O manifesto é entregue dinamicamente pelo backend a partir da release aprovada.

## Segurança e pendências

- Não habilitar `AUTO_UPDATE` com chave de teste, endpoint HTTP, URL fictícia ou segredo ausente.
- Não armazenar a chave privada em arquivos versionados ou logs.
- A assinatura Authenticode de MSI/EXE é independente da assinatura Minisign dos ZIPs do updater.
- A primeira atualização deve ser homologada em VM isolada antes de ativar o canal para instalações reais.
- Provisionar chaves, endpoint HTTPS, origem pública/armazenamento, publicar uma release BETA e validar o fluxo completo antes de considerar o autoupdate operacional.

**Conclusão:** o código e os gates de build estão preparados, mas o autoupdate ainda não deve ser anunciado como ativo até que a infraestrutura e a primeira release assinada sejam provisionadas e testadas.
