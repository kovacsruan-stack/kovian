# Macrobloco 6 — Segurança de Fronteira da API

## Objetivo

Fechar o hardening dos endpoints profissionais que recebem identificadores, paginação ou janelas estruturais diretamente do cliente.

## Implementado

### Workout Plans
- controllers passam a validar parâmetros de paginação;
- tamanho máximo de página: 100;
- páginas negativas são normalizadas;
- week/session opcionais são normalizados para valores positivos;
- consultas de planos, planos do treinador e atribuições recebem os mesmos limites.

### Workout Feedback
- histórico por `clientId` deixou de aceitar acesso direto de qualquer CLIENT;
- ADMIN possui acesso global;
- TRAINER depende de `trainerClientAccessPolicy.hasAccess`;
- criação de feedback continua restrita a CLIENT.

### Fonte de verdade
Nenhuma nova regra paralela de propriedade foi criada. A autorização usa a política de acesso de treinador já existente.

## Critério

Identificadores vindos do cliente não devem permitir acesso cruzado a dados profissionais. A borda HTTP deve aplicar limites antes de atingir repositórios e serviços.

## Validação

Alterações aplicadas diretamente no GitHub. Não há CI registrado nesta sessão, portanto não há declaração de build/testes verdes.
