# Base de Conhecimento da IA — Team RK

## Objetivo

A IA do Team RK não deve ser considerada “treinada” apenas porque recebeu livros ou artigos. A arquitetura adotada é uma base de conhecimento versionada e auditável, preparada para RAG e futura recuperação vetorial.

## Camadas

1. **Fonte** — livro, artigo, guideline ou outra referência autorizada.
2. **Documento** — obra ou seção importada, com capítulo/páginas.
3. **Chunk** — trecho recuperável, com hash e metadados.
4. **Embedding** — campo preparado por modelo externo, sem assumir um provedor.
5. **Retrieval** — busca atual textual; recuperação vetorial poderá ser adicionada sem mudar o contrato.
6. **Audit** — cada recuperação recebe correlationId e registra posição, método e score.
7. **Resposta** — a camada de IA deve manter a referência dos chunks utilizados.

## Regras

- Não cadastrar uma das “7 referências” sem o nome/arquivo correto da fonte.
- Não inventar capítulos, páginas ou trechos.
- Não copiar integralmente obras protegidas.
- O sistema guarda metadados e trechos necessários para recuperação conforme os direitos de uso disponíveis.
- Conteúdo externo deve permanecer identificado pela fonte.
- Feedback humano não altera automaticamente a base de conhecimento.
- Alterações na base devem ser reprocessáveis por hash.

## Estado atual

- Schema persistente criado.
- Ingestão idempotente por SHA-256.
- Chunking determinístico.
- Busca textual inicial.
- Auditoria de recuperação.
- Campo preparado para embeddings.
- RAG ainda não está ligado ao Copilot.
- As sete referências científicas originais ainda precisam ser cadastradas com seus dados exatos antes da ingestão.

## Próxima etapa

Conectar a recuperação ao contexto do Copilot, incluir citações internas de fonte/capítulo/página e adicionar uma estratégia vetorial quando o PostgreSQL de produção tiver extensão/infraestrutura compatível.
