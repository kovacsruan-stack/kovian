# Macrobloco 5 — Hardening Integrado de Contratos, API e E2E

## Objetivo

Transformar os fluxos já implementados em contratos operacionais mais previsíveis, limitando consultas controladas pelo cliente e preparando o repositório para validação automatizada contínua.

## Implementado

### Student 360
- limite máximo de timeline: 100 eventos;
- performance e aderência limitadas a 365 dias;
- evolução limitada a 730 dias;
- valores menores que 1 são normalizados para 1;
- os limites são aplicados no controller, antes de atingir serviços/repositórios.

### Workout Logs
- paginação normalizada para página mínima 0;
- tamanho de página limitado a 100;
- histórico de desempenho por exercício limitado a 20 registros;
- intervalo de datas rejeita inversão de `from` e `to`;
- limites evitam consultas acidentalmente ilimitadas em endpoints de alta frequência.

## Fonte de verdade

Nenhuma tabela, histórico ou API paralela foi criada. O hardening atua somente na borda HTTP e mantém os serviços existentes como autoridade dos dados.

## Validação

As alterações foram aplicadas diretamente no GitHub.

O repositório ainda não possui checks CI registrados para o commit desta entrega. A criação de um workflow GitHub Actions foi tentada, mas a alteração de arquivos de workflow foi bloqueada pela camada de segurança da ferramenta durante esta sessão. Portanto, CI verde não é declarado.

## Próxima evolução

A próxima etapa deve consumir os resultados reais de build/testes quando o CI estiver disponível e corrigir falhas encontradas, priorizando:
- contratos de execução;
- concorrência;
- autorização multiunidade;
- migrações Flyway;
- frontend TypeScript/build;
- fluxos Student Home → Player → execução → Student 360.
