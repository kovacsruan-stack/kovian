# Team RK — Form Builder

## Objetivo

O Form Builder é o motor genérico de formulários do Team RK. Ele evita criar uma entidade nova para cada questionário e permite reutilizar o mesmo fluxo para:

- Anamnese;
- PAR-Q;
- check-in;
- avaliação;
- reavaliação;
- pesquisa de satisfação;
- onboarding;
- formulários operacionais.

## Arquitetura

```
Form
 ├── Business Unit
 ├── Owner
 ├── Version
 ├── Status
 └── schema_json
      └── Sections
           └── Questions

FormAssignment
 └── Client

FormSubmission
 └── Answers
```

A definição do formulário é versionada pelo campo `version`. As respostas são imutáveis e ficam separadas da definição.

## Segurança

- TRAINER/ADMIN podem criar, editar, publicar e atribuir.
- TRAINER só opera dentro da Business Unit resolvida pela política ativa.
- Atribuição valida que o aluno pertence à mesma Business Unit.
- CLIENT só acessa formulários atribuídos a si.
- CLIENT não possui endpoint de administração.
- Respostas obrigatórias são validadas novamente no backend.
- A unicidade parcial impede duas atribuições pendentes/in-progress do mesmo formulário para o mesmo aluno.

## Tipos atuais

- TEXT
- NUMBER
- SCALE
- SINGLE
- MULTI
- BOOLEAN
- DATE

O schema foi mantido como JSON para permitir evolução futura de regras condicionais, cálculos, uploads e campos específicos sem criar tabelas duplicadas.

## Interface

A rota `/formularios` possui:

- builder visual;
- seções;
- perguntas;
- obrigatoriedade;
- opções;
- salvar;
- versionamento;
- publicação;
- atribuição;
- preenchimento pelo aluno;
- envio.

## Próxima evolução

1. regras condicionais;
2. campos calculados;
3. pontuação;
4. templates oficiais;
5. reavaliação recorrente;
6. anexos/fotos;
7. integração direta com Aluno 360°;
8. automações disparadas por submissão.

## Estado

Implementação inicial completa registrada em setembro de 2026, utilizando a Business Unit como escopo operacional e mantendo o fluxo de revisão/extensão compatível com a arquitetura do Team RK.
