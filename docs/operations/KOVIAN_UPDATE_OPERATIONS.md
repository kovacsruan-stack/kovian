# KOVIAN 2.0 — Guia de Operações do Update Center

**Data**: 2026-11-08  
**Ambiente Operacional**: Studio RK — Curvelo/MG  
**Canal**: `BETA`  
**Perfil**: Download Automático + Aprovação do Administrador  

---

## 1. Operação Cotidiana no Studio RK

O KOVIAN 2.0 foi configurado para operar de forma transparente e não intrusiva no computador do Studio RK.

### 1.1 Verificação de Atualizações
- **Na Abertura do Aplicativo**: Uma consulta rápida em segundo plano é disparada para o endpoint `/api/updates/check`.
- **Intervalo Automático**: A cada 6 horas (21.600 segundos), o serviço realiza nova consulta silenciosa.
- **Verificação Manual**: O administrador pode clicar em **"Verificar Agora"** a qualquer momento na aba de Atualizações.
- **Resiliência a Falhas de Conexão**: Se o computador estiver sem internet ou o servidor de releases estiver fora do ar, o KOVIAN abre normalmente e continua funcionando com a versão local sem exibir mensagens de erro intrusivas.

### 1.2 Download em Segundo Plano
- Quando uma nova versão compatível é disponibilizada no canal `BETA`, o download é iniciado automaticamente em segundo plano.
- O progresso real (bytes baixados, total e porcentagem) pode ser acompanhado no painel sem interromper os treinos ou agendamentos.
- O arquivo é armazenado no diretório de isolamento temporário:
  `%LOCALAPPDATA%\KOVIAN\updates\staging\`

### 1.3 Notificação e Aprovação Administrativa
- Uma vez concluído o download e confirmada a integridade criptográfica (assinatura Minisign e SHA-256), um aviso destacado surge na interface:
  > **Atualização Pronta para Instalação: Versão v2.0.1 (Canal BETA)**
- A tela apresenta:
  - Versão atual instalada vs nova versão.
  - Resumo das mudanças e correções.
  - Componentes afetados (Desktop, Backend, Banco de Dados).
  - Estado da validação de segurança.
- O operador tem duas escolhas claras:
  1. **"Instalar Agora"**: Dispara a transição de atualização.
  2. **"Adiar"**: Mantém o pacote baixado e preservado localmente, lembrando novamente no próximo ciclo operacional sem necessidade de novo download.

---

## 2. Barreira de Proteção contra Atualizações Durante Operações Críticas

O sistema conta com o mecanismo `criticalOperationsGuard.ts` que bloqueia o reinício da aplicação caso:
- Haja prescrição de treino ou avaliação física em andamento no módulo do **Treinador Ruan**.
- Haja fechamento de caixa ou baixa financeira em processamento no módulo **Financeiro**.
- Haja comandos pendentes na fila de saída (Outbox durável) aguardando sincronização.

Nesses casos, a aplicação avisa:
> *"REINÍCIO BLOQUEADO: Uma operação crítica está em andamento. Finalize a tarefa antes de reiniciar."*

---

## 3. Procedimento de Instalação e Troca Atômica

1. O administrador clica em **"Instalar Agora"**.
2. O sistema realiza um snapshot da versão operacional atual para `%LOCALAPPDATA%\KOVIAN\updates\previous\`.
3. É gerado um backup de segurança do PostgreSQL (`pg_dump -Fc`) em `artifacts/private-install/backups/`.
4. As migrations compatíveis do Flyway (Expand-and-Contract) são executadas no PostgreSQL.
5. O executável e o backend JAR são substituídos atomicamente.
6. A aplicação reinicia e executa o **Smoke Test de Saúde Pós-Atualização**.
7. Confirmada a saúde, o status é promovido para `INSTALLED_SUCCESSFULLY` e gravado no histórico de auditoria.
