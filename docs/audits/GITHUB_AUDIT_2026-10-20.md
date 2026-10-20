# Auditoria geral do KOVIAN — 2026-10-20

## Escopo

Auditoria do `origin/main` recebido em 2026-10-20, commit `c610ad270ad614adcf740abbe6a472239d310a8a`, após as atualizações efetuadas no Google AI Studio. A verificação inclui o delta em relação ao anterior `main` (`b8f306f`), frontend React/Vite, API Spring Boot, PostgreSQL/Flyway, dependências frontend, containers e configuração de deploy. Nenhum deploy ou cobrança real foi efetuado.

## Correções validadas nesta revisão

- **Restaurado `package-lock.json`** a partir do commit pai `b8f306f`. O `package.json` não mudou nos commits do AI Studio. A exclusão do lockfile quebrava `npm ci`, usado pelo Dockerfile e pelos workflows do GitHub Actions.
- **Atualizado Nginx** de `1.27-alpine` para `1.30-alpine`; o build local do frontend passou com validação `nginx -t`.
- **Atualizado Tomcat embutido** de `10.1.59` para `10.1.61`; os testes de API e o build local do container passaram.
- **Adicionado `.dockerignore` na raiz** para impedir que `.git`, artefatos do AI Studio, dependências, builds, logs, backups locais e arquivos `.env` sejam enviados no contexto de build do frontend.

## Verificações executadas

| Verificação | Resultado |
| --- | --- |
| `npm ci --dry-run --ignore-scripts --no-audit --no-fund` | Aprovado após restaurar o lockfile |
| `npm run build` | Aprovado |
| `npm test` | 175 aprovados, 0 falhas |
| `npm audit --audit-level=high` | 0 vulnerabilidades reportadas no grafo npm restaurado |
| `scripts/run-postgres-integration.ps1` | 219 testes Java aprovados, 0 falhas/erros/pulados; PostgreSQL 16 e 24 migrações Flyway verificados |
| Docker frontend | Build aprovado; `nginx -t` aprovado |
| Docker API | Build aprovado |
| `git diff --check` | Aprovado |
| Busca de padrões de segredos conhecidos | Nenhuma chave Google, segredo de webhook, chave privada ou token GitHub detectado. Os padrões `sk_live_`/`sk_test_` encontrados são fixtures de teste, não credenciais reais identificadas. |

## Achados pendentes — não considerar release-ready

### Alta prioridade: segurança Spring Security / suporte OSS

O projeto usa Spring Boot `3.5.16`; essa foi anunciada oficialmente como a última versão de código aberto da linha `3.5.x`. O grafo atual da aplicação resolve Spring Security `6.5.11`. A página oficial Spring Security lista o CVE-2026-41707 e associa a correção à versão `6.5.12`, mas a resolução do artefato público `org.springframework.security:spring-security-bom:6.5.12` falhou neste ambiente. O pacote comercial pode exigir acesso ao repositório Spring Enterprise; por isso, não foi forçada uma versão inexistente no Maven Central nem feita uma migração major automática. É necessário resolver a distribuição corrigida via fonte autorizada ou planejar migração testada para uma linha OSS suportada.

A varredura OWASP Dependency-Check de Java **continua inconclusiva**, porque falta uma chave válida da NVD. `npm audit` cobre o ecossistema npm, não substitui essa varredura Java.

### Funcionalidade incompleta do AI Studio: agendamento por crédito

`src/components/GuidedMakeupBookingModal.tsx` foi adicionada, porém não é importada/instanciada pelo portal. A barra de navegação inferior tem CSS, mas nenhum JSX correspondente. Além disso, o modal propõe horários fixos em vez de consultar disponibilidade e, ao confirmar, usa a criação genérica de agendamento e reduz o saldo apenas no estado do frontend; não registra a baixa de crédito no ledger transacional do backend. Não integrar esse modal nem anunciar o fluxo como funcional até criar/testar uma API autenticada que faça a reserva e resgate de crédito atomicamente e derive o saldo do backend.

### Hospedagem gratuita ainda não configurada

`render.yaml` mantém `plan: starter` para a API e para o PostgreSQL, portanto não representa uma configuração de custo zero. Nenhum serviço foi criado ou implantado nesta auditoria. O faturamento Live da Stripe permanece desativado.

### Higiene do repositório

Os commits do AI Studio adicionaram artefatos de planejamento temporário e imagens que não aparecem referenciados pelo código atual. Recomenda-se revisão de retenção desses arquivos depois de confirmar que não são necessários no fluxo de trabalho do Studio.

## Decisão desta revisão

As correções seguras de reprodutibilidade e imagens-base foram aplicadas e validadas no snapshot de auditoria. O projeto **não deve ser declarado totalmente liberado para produção** até resolver o alerta de Spring Security, concluir a varredura NVD e implementar corretamente o fluxo de créditos. A publicação dessas correções não realiza deploy nem habilita cobranças.