# Studio RK — acompanhamento quinzenal no KOVIAN

## Decisão de produto
- O KOVIAN é o histórico central do aluno.
- O treinador/administrador é o único operador do módulo nutricional.
- O nutricionista não recebe usuário, convite, token ou acesso ao KOVIAN.
- A aprovação nutricional é registrada pelo administrador somente depois da validação presencial do profissional, com nome e CRN.
- O envio de mensagens Evolution permanece desabilitado por padrão.

## Implementado nesta etapa
- Migração V40: meal_plan_json em trainer_nutrition_plans.
- Migração V40: tabela trainer_wellness_checkins, índices, chave estrangeira composta e RLS com ENABLE e FORCE.
- API autenticada para listar e registrar check-ins por tenant.
- Validação de escalas e percentuais; conflito HTTP 409 para check-in duplicado na mesma data.
- Normalização do JSON de refeições com limite de 40 refeições e limites de tamanho por campo.
- Painel interno de check-in com energia, sono, adesão ao treino, adesão alimentar, fadiga, dor e observações.\n- Formulário individual público por link temporário, sem login ou Portal do Aluno. O link será protegido por token aleatório armazenado apenas como hash, expiração, uso único, limite de tentativas e escopo tenant/aluno.
- Geração de documento de plano alimentar via impressão do navegador para salvar como PDF, somente após aprovação registrada.
- Contratos automatizados para a migração, API e bloqueio de PDF antes da aprovação.

## Ainda não ativado / próxima etapa obrigatória
1. Criar e validar o formulário público individual por token, o ciclo de vida do convite e o consentimento LGPD.
2. Agendador de 15 dias e fila idempotente de convites/lembretes. Não criar envios pendentes até validar opt-in e o fluxo público.
3. Evoluir Evolution API para envio de documentos (PDF), callbacks de entrega e webhook HTTPS acessível. O envio está bloqueado por KOVIAN_WHATSAPP_SEND_ENABLED=false.
4. Confirmar mecanismo MFIT realmente disponível para o tenant. O adaptador backend atual é governado por preview/aprovação e não afirma executar mutações remotas; o conector MFIT requer confirmação humana em cada operação.
5. Comparação de check-ins e avaliações físicas por período, com alertas revisáveis pelo treinador.
6. Homologar migração V40 em banco local isolado, backup, validação de RLS e só então planejar atualização da base do Studio RK.

## Segurança e operação
- Não executar V40 em Supabase/produção nesta etapa.
- Não expor Evolution API local nem gerar QR do número oficial.
- Não enviar mensagens, documentos ou notificações reais.
- Não criar recursos pagos.
- Não incluir dados clínicos em logs ou em mensagens de WhatsApp.
- O PDF final deve ser gerado apenas para um plano com aprovação registrada pelo nutricionista.
