# Studio RK — piloto operacional (estado de implementação)

## Objetivo
Preparar o workspace privado do KOVIAN para avaliação operacional do Studio RK, sem autenticação no fluxo de demonstração e sem escrever dados em serviços hospedados.

## Escopo já disponível na interface
- Cadastro, edição, pesquisa, arquivamento e restauração de clientes, com validação de e-mail/telefone, prevenção de duplicidade e observações administrativas.
- Importação CSV com validação, preservação de observações, IDs sequenciais sem colisão e proteção contra fórmulas em células.
- Agenda com visualização em lista, dia e semana, filtros e navegação por datas.
- Validação de conflitos de horário considerando a duração do serviço.
- Catálogo de serviços e ativação/desativação.
- Turmas/sessões em grupo, capacidade, lista de espera e registro de presença; criação com data/hora futura válida e bloqueio de novas inscrições em sessões encerradas.
- Planos/contratos e lançamentos financeiros demonstrativos.
- Exportação CSV por módulo e backup/restauração JSON local, com validação de contatos e observações antes de substituir o workspace.
- Preferência de idioma e personalização de marca.

## Ajustes desta entrega
- Marca inicial definida como **Studio RK**, sigla **RK** e cor principal verde `#16845B`.
- Dados fictícios de clientes, agenda, financeiro, turmas e contratos removidos dos dados iniciais.
- Catálogo inicial adaptado para Funcional, Funcional Kids e Personal Trainer.
- O workspace começa vazio para não confundir exemplos com alunos ou movimentações reais.

## Regras de validação adicionadas nesta rodada

- Cadastro e edição rejeitam e-mails malformados e telefones preenchidos com menos de 8 dígitos.
- E-mail e telefone não podem duplicar outro cliente não arquivado, respeitando o código de país para telefone.
- IDs de novos clientes, sessões e registros importados usam sequência baseada no maior ID atual, evitando colisões por múltiplas ações no mesmo milissegundo.

- IDs de agendamentos, lançamentos financeiros, serviços e contratos também usam sequência baseada no maior ID atual.
- Restaurar cliente arquivado verifica novamente duplicidade de e-mail e telefone antes de reativar.
- Editar agendamento revalida cliente ativo, serviço ativo, data/horário futuro e conflito de duração.
- Lançamentos financeiros exigem descrição, valor positivo e data válida; catálogo impede nomes duplicados ao editar e limita duração/categoria.
- Importação CSV considera apenas clientes não arquivados para detecção de duplicidade e aplica o mesmo limite de 120 caracteres do cadastro.
- Observações têm limite de 1.000 caracteres e são preservadas na importação CSV e no backup.
- Restauração JSON valida e-mail, telefone e observações antes de alterar qualquer estado.
- Restauração JSON rejeita contatos duplicados entre clientes ativos e listas de presença inconsistentes (capacidade, duplicidades, presença sem inscrição ou sobreposição entre lista de espera e inscritos).
- Importação CSV verifica e-mail e telefone independentemente, evitando importar duplicatas quando apenas um dos contatos coincide.
- Importação CSV aplica limites de tamanho por campo e o modal cancela leituras antigas, descarta resultados obsoletos e limpa a prévia anterior ao selecionar outro arquivo.
- Turmas não podem ser criadas em horários passados e não aceitam novas inscrições após cancelamento ou conclusão.
- Presença pode ser registrada individualmente por aluno; ações duplicadas são bloqueadas na interface.
- Lista de espera tem promoção controlada quando existe vaga; turmas podem ser concluídas ou canceladas sem apagar o histórico.

## Limites de segurança
- O modo privado continua sendo uma demonstração local: registros ficam no armazenamento do navegador.
- Não há sincronização entre dispositivos, API ou Supabase.
- Não inserir dados reais de alunos, dados de saúde ou informações financeiras oficiais neste modo.
- A proteção do Preview não substitui autorização por usuário/tenant na API.
- Nenhuma migration, dado remoto, serviço Render ou ambiente Production foi alterado.

## Checklist de validação manual
1. Abrir o Preview privado e confirmar a identificação Studio RK.
2. Cadastrar, editar, pesquisar e arquivar um cliente de teste fictício.
3. Importar um CSV de teste e conferir linhas inválidas/duplicadas.
4. Criar serviços fictícios e agendamentos em horários sobrepostos e não sobrepostos.
5. Criar uma turma, inscrever clientes fictícios, testar lista de espera e presença.
6. Criar contrato e lançamento financeiro fictícios.
7. Exportar CSV e backup JSON; limpar os dados de teste e restaurar o backup.
8. Recarregar a página e confirmar persistência apenas no mesmo navegador.
9. Confirmar que o aviso de demonstração permanece visível.

## Próximos marcos para operação real
- Definir um mecanismo de acesso operacional sem expor credenciais privilegiadas no browser.
- Disponibilizar API em ambiente de Preview e configurar a URL base.
- Ligar os módulos de clientes, agenda, presença/reposições e financeiro aos endpoints existentes.
- Implementar e validar recorrência de horários/aulas, capacidade por faixa horária e regras de reposição do Studio RK.
- Executar testes de integração, segurança, backup/restauração e aceite operacional antes de qualquer produção.
