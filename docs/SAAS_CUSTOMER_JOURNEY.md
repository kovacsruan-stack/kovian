# Jornada de compra e ativação do KOVIAN

## Fluxo implementado

1. **Landing pública:** apresenta o produto, benefícios, módulos, pacotes propostos e acesso à demonstração em /demo.
2. **Escolha do pacote:** preserva o plano selecionado durante o login OIDC. A escolha não inicia cobrança nem concede acesso pago.
3. **Autenticação:** o usuário entra pelo provedor OIDC configurado. O frontend evita trocar o mesmo código de autorização mais de uma vez quando o React StrictMode repete efeitos.
4. **Provisionamento self-service:** depois do login, a API exige identidade OIDC validada e e-mail verificado. POST /api/onboarding/workspaces cria workspace, associação OWNER, perfil comercial, fuso, branding padrão, assinatura FREE e auditoria em uma transação. A chave de idempotência permite repetição segura e rejeita a mesma chave com dados diferentes.
5. **Personalização:** o proprietário/admin define nome, nome curto e cor; pode enviar, pré-visualizar, substituir ou remover um logotipo PNG/JPEG. A API valida assinatura real, conteúdo decodificável, dimensões máximas de 2048 × 2048 e tamanho máximo de 512 KiB. Upload e remoção são auditados.
6. **Dados do negócio:** o perfil permite segmento, telefone, site e fuso IANA, sincronizado com a agenda.
7. **Checklist e tutorial:** as etapas de identidade, serviço, disponibilidade, página pública e primeiro agendamento são calculadas a partir dos dados carregados. O tutorial abre automaticamente na primeira visita e pode ser pausado e retomado; as preferências ficam no servidor por associação de membro, com fallback local.
8. **Primeira operação:** a pessoa conclui o cadastro de serviço, configura horários, ativa o agendamento público e cria o primeiro agendamento no painel. O link público utiliza nome, cor e logotipo do tenant somente quando a página de agendamento está ativada.

## Validação concluída nesta rodada

- OIDC E2E executado com Keycloak real local: login de e2e-owner, listagem do workspace autorizado, negação HTTP 403 ao acessar outro tenant, provisionamento self-service pela API e pelo formulário real da interface, seleção do workspace recém-criado, repetição idempotente e conflito HTTP 409 quando a mesma chave recebe dados diferentes.
- O teste E2E confirmou que o código OIDC não é trocado duas vezes; antes da correção, a segunda troca falhava com invalid_grant.
- Flyway aplicou V1–V22 em PostgreSQL 16 descartável e mvnw clean verify passou com 126 testes, incluindo 33 testes de integração PostgreSQL.
- Build de produção web, 86 testes de contrato Node, browser smoke, sintaxe do E2E, auditoria npm de dependências de produção e git diff --check passaram.
- A migração e o teste usaram banco descartável, removido após a execução. Nenhuma migração foi aplicada a uma base persistente nem foi feito deploy.

## O que ainda não está pronto para venda

- O auto-registro/criação de usuário no provedor OIDC não foi configurado e validado como parte do produto; a identidade precisa existir no provedor antes do login.
- A jornada não é ainda um único assistente transacional para configurar branding, serviço, expediente, recursos e primeira reserva; hoje o checklist navega para as áreas existentes.
- Convites ainda dependem de entrega manual do token; envio de e-mail transacional não está configurado.
- Os planos pagos continuam inativos até aprovação comercial. O checkout Mercado Pago não foi testado no sandbox nesta rodada.
- Ainda faltam testes de pagamento aprovado/recusado/atrasado, estornos, chargebacks, retentativas, conciliação, alertas e recuperação operacional.
- Medição real de uso de IA, quotas de IA e gates de automação por plano ainda não estão completos.
- O E2E cobre autenticação, isolamento entre tenants e provisionamento; não cobre ainda o ciclo inteiro de compra Mercado Pago até primeira reserva em browser.

## Segurança

Landing page e tutorial não são fonte de autorização. O backend continua responsável por identidade, tenant, papel, limites, cobrança e acesso a dados. O plano selecionado no navegador nunca prova pagamento. Os planos pagos não devem ser ativados antes dos gates comerciais, financeiros e operacionais.
