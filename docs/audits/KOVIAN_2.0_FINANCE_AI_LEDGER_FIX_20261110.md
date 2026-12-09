# KOVIAN 2.0 — Correção do ledger financeiro nas ferramentas de IA

**Data:** 10/11/2026  
**Host:** RUAN-NOTE via SentinelX  
**Repositório:** `D:\GitHub\kovian`  
**Branch:** `feat/kovian-private-windows-desktop`  
**HEAD de referência:** `20296a22a1df`

## Problema confirmado

A ferramenta interna de IA consultava `settled_amount` e `outstanding_amount` como se fossem colunas de `finance_documents`. A migration fundacional V13 não define essas colunas. Os recebimentos são registros imutáveis em `finance_document_settlements.amount`, relacionados por tenant e documento.

A consulta somente leitura ao PostgreSQL persistente confirmou esse contrato de dados. O schema continua em V38; nenhuma migration foi executada.

## Alteração

- Resumo mensal: calcula liquidações por documento com `LEFT JOIN LATERAL` correlacionado por tenant/documento; evita agregação global de outros tenants e aproveita o índice composto de settlements.
- Inadimplência: utiliza o mesmo ledger com `LEFT JOIN LATERAL`, considera apenas `RECEIVABLE` com status `OPEN` ou `PARTIALLY_SETTLED`, e calcula o saldo sem depender de colunas inexistentes.
- O Student 360 também passou a calcular o saldo residual com o ledger de liquidações via busca correlacionada `LATERAL`; documentos parcialmente pagos não são mais apresentados pelo valor bruto.
- Os totais monetários permanecem em `BigDecimal` e a formatação das mensagens usa locale `pt-BR` explícito.
- Ambos os fluxos preservam o escopo de tenant e não alteram registros financeiros.
- O resumo da ferramenta foi corrigido para não afirmar que também calcula despesas.

## Testes adicionados

1. Resumo mensal deriva valores do ledger de liquidações e filtra recebíveis não anulados.
2. Inadimplência deriva saldo em aberto do ledger e mantém filtro/ordenação determinísticos.
3. Student 360 apresenta o saldo residual após liquidações parciais e mantém a classificação de atraso.

## Evidências

| Validação | Resultado |
|---|---:|
| Teste direcionado InternalBusinessToolsServiceTest | 5/5 |
| Maven completo | 314 executados, 0 falhas, 0 erros, 4 ignorados |
| Frontend + Node | 407/407 |
| Build Vite | 1.628 módulos |
| Contratos da plataforma | 2 produtos, 5 contratos, 33 módulos |
| SQL EXPLAIN contra PostgreSQL V38 | 3/3 consultas com `LEFT JOIN LATERAL` aprovadas; índice `ix_finance_settlements_tenant_document`, somente leitura |
| Pacote Spring Boot local | 66.141.061 bytes; SHA-256 `2AAC6932A77ACE83FFCD894CD3F29390D12E965985CCABC3E6143C29C2FD3B09` |
| git diff --check | Aprovado |

## Riscos e próximos passos

- Os testes Java unitários usam mocks; o plano das três consultas foi validado com `EXPLAIN` no PostgreSQL persistente, mas ainda falta executar cenários com documentos/liquidações reais em banco descartável.
- O backend não estava ativo na inspeção; health em `127.0.0.1:18741` indisponível.
- Banco persistente V38 não foi migrado para V41. A compatibilidade completa do backend atual precisa de homologação controlada.
- Cargo/Rust/MSVC indisponíveis; Tauri não compilado nesta rodada.
- Hashes da instalação privada verificados e inalterados: EXE `629AC0206C85ED67B6F6C0C7195D62BB716B1F3A8BBE723634CFFA7BB8BFCE27`; JAR `807835F365B67578E53A082E110B19C3C0EE966315E8689FE5551A7BF83E1A2C`.
- Nenhuma alteração no Desktop instalado, banco persistente, MFIT ou serviços externos.
