# KOVIAN 2.0 — Auditoria de Financeiro e Cofre DPAPI
Data: 10/11/2026

## Escopo

Correções incrementais no backend desktop, sem alterar o banco persistente, instalador instalado, runtime em execução ou integração externa MFIT.

## Financeiro — inadimplência sem totais truncados

O recurso `finance.get_overdue_receivables` limita a lista de documentos retornados a 20 registros. Antes desta correção, a contagem e o total em aberto eram calculados somente sobre esses 20 registros, podendo subestimar a inadimplência real quando havia mais documentos vencidos.

A consulta agora calcula `COUNT(*) OVER()` e `SUM(... ) OVER()` antes do `LIMIT 20`. O retorno mantém a lista limitada e distingue:
- `count`: quantidade total de documentos vencidos;
- `returnedCount`: quantidade de registros efetivamente apresentados (máximo 20);
- `totalOverdueAmount`: saldo em aberto agregado de todos os documentos elegíveis.

O resumo em português informa o total global e quantos registros mais antigos foram apresentados. A consulta continua isolada por tenant e calcula liquidações via `LEFT JOIN LATERAL`, apoiando-se no índice composto por tenant/documento.

## Regressão de governança MFIT

A homologação PostgreSQL revelou que um cenário antigo tentava registrar `clients.profile.read` como prévia de mutação. O catálogo já classifica essa capacidade como somente leitura e o adaptador corretamente a rejeita antes de qualquer persistência. O cenário de integração foi corrigido para usar `clients.profile.change.preview` para a mutação; a classificação `MFIT_ORIGIN` da leitura foi preservada em asserção própria. Foi adicionado `MfitIntegrationAdapterServiceTest` para garantir HTTP 400 e zero interações com JDBC ao tentar criar uma prévia de mutação com capacidade somente leitura.

## Cofre Windows — timeout e prevenção de deadlock

As chamadas PowerShell usadas para DPAPI Protect/Unprotect agora:
- capturam stdout/stderr em memória por leitor concorrente em thread virtual, evitando bloqueio por pipe cheio;
- aguardam no máximo 15 segundos;
- encerram o processo e descendentes em caso de timeout;
- restauram a flag de interrupção da thread quando interrompidas;
- limitam a captura a 8 KB, continuam drenando a saída após exceder o limite e não persistem a saída DPAPI em arquivo temporário (evita gravar em disco a chave mestre descriptografada);
- não registram valores secretos nem conteúdo da saída nos logs.

O caminho continua fail-closed: falha ou timeout do DPAPI não habilita fallback de chave mestre em texto puro no Windows.

## Documentação

`desktop/README.md` atualizado para refletir 42 migrations presentes no repositório e os nove slots atualmente suportados pelo cofre. A documentação ressalta que a versão presente no código não autoriza aplicar migrations automaticamente; a versão instalada no banco deve ser verificada separadamente.

## Segurança e preservação

- Nenhuma migration executada.
- Nenhuma escrita no PostgreSQL persistente.
- Nenhum segredo, token ou credencial lido ou alterado.
- Nenhuma chamada de escrita ao MFIT.
- Nenhum reinício de serviço, instalação, substituição do executável ou atualização do JAR instalado.
- Branch, HEAD e alterações preexistentes preservados.
- Backups automáticos dos arquivos modificados gravados em `.sentinel-backups`.

## Validação

Validações executadas:
- Maven `clean verify` no código atual: 315 testes, 0 falhas, 0 erros, 4 ignorados.
- Integração PostgreSQL 16 descartável no código atual: 357 testes, 0 falhas, 0 erros, 2 ignorados; migrations V1–V41 aplicadas somente ao container temporário, papéis restritos e FORCE RLS verificados.
- Testes direcionados após a última refatoração DPAPI: 20 testes, 0 falhas, 0 erros, incluindo chamadas reais Windows DPAPI Protect/Unprotect.
- Frontend: 408 testes aprovados e build TypeScript/Vite concluído (1.628 módulos transformados).
- Contratos de plataforma: 2 produtos, 5 contratos e 33 módulos registrados.
- `git diff --check` e `cargo fmt --check` aprovados.
- `cargo test` não pôde compilar por ausência do linker MSVC `link.exe` no host; não é falha de teste Rust.

## Limitações restantes

- O teste unitário valida a interpretação dos metadados agregados; a consulta deve também ser exercitada com massa de dados PostgreSQL descartável contendo mais de 20 documentos vencidos e liquidações parciais.
- A execução real de DPAPI depende do Windows e do perfil do usuário que protegeu a chave; a suíte executada em ambiente não Windows não substitui a homologação real no host.
- O limite de 20 itens da resposta foi mantido intencionalmente para controlar payload e latência.
