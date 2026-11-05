# Studio RK — piloto operacional (estado de implementação)

## Objetivo
Preparar o workspace privado do KOVIAN para avaliação operacional do Studio RK, sem autenticação no fluxo de demonstração e sem escrever dados em serviços hospedados.

## Escopo já disponível na interface
- Cadastro, edição, pesquisa, arquivamento e restauração de clientes.
- Importação CSV com validação e proteção contra fórmulas em células.
- Agenda com visualização em lista, dia e semana, filtros e navegação por datas.
- Validação de conflitos de horário considerando a duração do serviço.
- Catálogo de serviços e ativação/desativação.
- Turmas/sessões em grupo, capacidade, lista de espera e registro de presença.
- Planos/contratos e lançamentos financeiros demonstrativos.
- Exportação CSV por módulo e backup/restauração JSON local.
- Preferência de idioma e personalização de marca.

## Ajustes desta entrega
- Marca inicial definida como **Studio RK**, sigla **RK** e cor principal verde `#16845B`.
- Dados fictícios de clientes, agenda, financeiro, turmas e contratos removidos dos dados iniciais.
- Catálogo inicial adaptado para Funcional, Funcional Kids e Personal Trainer.
- O workspace começa vazio para não confundir exemplos com alunos ou movimentações reais.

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
