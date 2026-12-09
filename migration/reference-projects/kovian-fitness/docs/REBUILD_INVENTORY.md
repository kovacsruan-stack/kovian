# KOVIAN Fitness — Inventário inicial para reconstrução

**Base analisada:** árvore Git da branch `main` em 2026-09-27.  
**Status:** inventário estrutural inicial; não é auditoria linha a linha nem validação de runtime.

## Evidências da árvore

- 2.025 caminhos rastreados.
- Frontend separado em `frontend/`, com páginas, serviços, store de autenticação, tipos, traduções e testes.
- Backend Java/Spring Boot na árvore `src/main/java`, com módulos de domínio e camadas de controller/service/repository/entity.
- Migrações e testes backend presentes.
- Há workflows GitHub Actions, Docker/configurações e arquivos de implantação. Não serão dependências obrigatórias do novo fluxo.

## Áreas de produto visíveis

Autenticação e perfil; dashboard; alunos e treinadores; treinos, templates e execução; sessões e calendário; avaliações e progresso; nutrição; notificações e comunicações; gestão/equipe; financeiro/comercial; conteúdo e aprendizagem; automações; IA; integrações e administração.

Esta lista é derivada de nomes de páginas/serviços/árvores e precisa ser confrontada com rotas reais, permissões e chamadas API. Não significa que cada módulo será reconstruído no primeiro MVP.

## Classificação inicial

| Área | Direção inicial |
|---|---|
| Login, sessão, papéis e isolamento | Reescrever e testar primeiro |
| Perfil e onboarding | Reconstruir após autenticação |
| Alunos, treinadores e permissões | MVP, com autorização no servidor |
| Planos/treinos, execução e progresso | MVP central |
| Agenda/sessões | MVP essencial ou fase 1.1, após mapear regras |
| Avaliações físicas | Mapear dados e privacidade; incluir após fluxo central |
| Nutrição, IA, wearables e câmera | Investigar e priorizar após MVP |
| Financeiro, comercial, contratos, inventário | Fase posterior, salvo requisito de lançamento |
| Gestão avançada, automações e analytics | Simplificar; fase posterior |
| Internacionalização | Manter estrutura simples, começar com pt-BR e não quebrar suporte existente sem decisão |

## Arquitetura alvo

- Frontend: React + TypeScript com estrutura comum do ecossistema.
- Backend: Java + Spring Boot, REST e camadas simples.
- PostgreSQL com migrações versionadas; Redis apenas se um caso real justificar.
- DTOs para contratos; controllers finos; regras em services; persistência em repositories.
- Autorização no servidor: aluno acessa apenas seus dados; treinador apenas alunos autorizados; admin com permissões explícitas.

## Próxima execução

1. Extrair inventário de rotas frontend e endpoints backend.
2. Mapear entidades/migrações e relações com dados pessoais.
3. Definir contrato de identidade e estratégia de sessão.
4. Construir primeiro fluxo vertical: autenticação → perfil → aluno → plano de treino → registro de execução.
5. Criar testes de autorização e isolamento com usuários fictícios.

## Limitações

Não foi possível executar build/testes locais nesta etapa: o host SentinelX está offline. Nenhum teste é considerado aprovado.