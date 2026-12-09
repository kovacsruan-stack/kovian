# Continuidade de execução quando uma frente bloquear

Data: 2026-10-14

## Regra de continuidade
Um bloqueio numa ferramenta, integração ou teste não encerra o trabalho. Registrar a limitação concreta, preservar o estado atual e mudar para uma frente independente que produza valor verificável.

## Ordem de fallback
1. Repetir uma vez com uma operação mínima e claramente delimitada, se parecer erro transitório.
2. Inspecionar capacidades e permissões; não contornar controles de segurança nem elevar privilégios sem autorização.
3. Trocar o mecanismo autorizado (por exemplo, edição estruturada em vez de script, ou testes unitários em vez de integração externa).
4. Se a alteração de código estiver bloqueada, avançar em revisão de código, matriz de riscos, contratos de teste, documentação operacional e critérios de aceite, sem fingir que houve alteração executável.
5. Continuar noutra frente independente do roadmap.
6. Anotar o que foi bloqueado, o fallback tentado, os resultados e o próximo passo.

## Guardrails do projeto
- Não fazer commit, push, deploy, reset, checkout ou troca de branch sem pedido explícito.
- Preservar todos os arquivos staged, unstaged, untracked e backups.
- Nunca limpar o repositório com comandos destrutivos.
- Não tocar no container persistente `kovi-ai-local-kovi-ai-1` nem em dados persistentes.
- Testes de banco devem usar infraestrutura descartável.
- Não declarar testes, alterações ou validações que não foram realmente executados.
- Não aumentar o percentual de conclusão sem atualizar as tarefas com evidências.
- Produção permanece bloqueada até satisfazer os gates de cobrança, integrações, segurança, backup/restore e aprovação operacional.

## Próximas frentes independentes
- Revisar as regras puras de validação de data/hora e conflitos de agendamento no frontend.
- Auditar fluxos de cobrança e a matriz de estados do Mercado Pago, priorizando testes offline determinísticos.
- Rever a separação entre modo demo/local e experiência autenticada.
- Criar casos de aceite para quota de uso da Kovi AI e integração de notificações.
- Melhorar runbooks e evidências de backup/restore sem executar operações destrutivas.
