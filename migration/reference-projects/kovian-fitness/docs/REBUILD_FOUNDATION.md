# KOVIAN Fitness — Fundação da reconstrução

**Status:** planejamento técnico inicial; não representa implementação nem validação de runtime.  
**Branch:** `rebuild/foundation-2026`  
**Regra de segurança:** `main` permanece intacta; não apagar registros, migrações, módulos, rotas ou histórico nesta fase.

## 1. Papel do produto

Sistema de operação do estúdio e acompanhamento de alunos. Deve servir ao treinador/administrador e ao aluno, com permissões diferentes e dados isolados por usuário/estúdio.

## 2. MVP reconstruído

1. Autenticação, recuperação de acesso e sessão estável.
2. Perfis e permissões de administrador/treinador/aluno.
3. Cadastro e gestão de alunos.
4. Fichas de treino, exercícios e atribuição ao aluno.
5. Registro de execução, evolução e avaliações.
6. Agenda e presença.
7. Mensalidades e estado de pagamento, sem processar pagamentos reais até definir provedor e requisitos.
8. Dashboard com indicadores derivados de dados reais.

Nutrição avançada, automações de mensagens e integrações externas entram após os fluxos essenciais.

## 3. Arquitetura proposta

- Frontend: React + TypeScript; rotas explícitas, guardas de sessão e componentes acessíveis.
- Backend: preservar Spring Boot/Java e a separação modular existente, salvo evidência técnica em contrário.
- Dados: PostgreSQL com migrações versionadas; Redis somente para casos que exijam cache, locks ou revogação.
- Contratos: DTOs versionados; controllers sem regra de negócio; autorização no servidor.
- Identidade: preparar integração com identidade KOVIAN, sem confiar em papel/role enviado pelo cliente.
- Arquivos: armazenamento com política de acesso, limites e validação; não presumir que disco local seja persistência de produção.

## 4. Fluxos críticos e critérios de aceite

- Login, logout, expiração e renovação de sessão sem loops ou tela piscando.
- Rotas públicas e protegidas comportam-se corretamente ao abrir URL direta.
- Aluno só acessa seus próprios dados; treinador acessa apenas alunos autorizados.
- Alterações em treinos e avaliações persistem após recarregar.
- Operações financeiras são auditáveis e não duplicam lançamentos.
- Estados de carregamento, vazio, erro e sucesso são consistentes.
- Layout funciona em telas móveis sem overflow horizontal.

## 5. Plano de validação

Sem GitHub Actions. Quando o ambiente estiver disponível, executar testes do backend, lint/test/build do frontend e QA manual dos fluxos críticos. Testar com dados fictícios. Não declarar login, build, navegador ou produção validados sem evidência.

## 6. Próxima etapa

Mapear auth, usuários/roles, rotas, entidades, migrações, integrações, testes e dependências. Para cada item, decidir **reaproveitar**, **reescrever**, **adiar** ou **investigar**. Preservar contratos e dados até existir plano de migração verificado.