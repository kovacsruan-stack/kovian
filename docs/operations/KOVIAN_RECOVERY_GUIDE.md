# KOVIAN 2.0 — Guia de Recuperação e Resiliência (Recovery Manager)

**Data**: 2026-11-08  
**Projeto**: KOVIAN 2.0 — Studio RK  
**Componente**: Recovery Manager  

---

## 1. Princípios da Recuperação Automática

O **Recovery Manager** protege a integridade operacional do Studio RK contra interrupções de serviço, travamentos ou incompatibilidades introduzidas durante atualizações de versão.

### Diretriz Máxima de Segurança
> **O banco de dados PostgreSQL operacional do Studio RK JAMAIS é restaurado automaticamente sobre dados reais.**
> A restauração de um backup antigo sem análise humana eliminaria pagamentos, frequências e alterações de treino ocorridas após o dump.
> A recuperação automática atua **estritamente sobre binários (executável Tauri, frontend e backend JAR)**.

---

## 2. Estrutura de Diretórios de Isolamento

```text
%LOCALAPPDATA%\KOVIAN\updates\
  ├── staging\                 # Pacotes baixados aguardando validação/aprovação
  │     └── 2.0.1\
  │           └── payload.zip
  ├── current\                 # Binários em execução ativa
  │     ├── kovian.exe
  │     └── kovian-api.jar
  ├── previous\                # Snapshot de segurança da versão imediatamente anterior
  │     ├── snapshot-manifest.json
  │     ├── kovian.exe
  │     └── kovian-api.jar
  ├── pending-update.v1.json   # Estado da atualização aprovada/adiada
  └── recovery-journal.v1.json # Livro de registro de incidentes e contagem de tentativas
```

---

## 3. Fluxo de Recuperação Automática

```mermaid
sequenceDiagram
    participant OS as Sistema Operacional Windows
    participant Client as Desktop KOVIAN
    participant Recovery as Recovery Manager
    participant DB as PostgreSQL 16 (Studio RK)

    Note over Client,Recovery: Instalação v2.0.1 autorizada pelo operador
    Recovery->>Recovery: Snapshot de current/ para previous/ (v2.0.0)
    Recovery->>OS: Aplica substituição de binários para v2.0.1
    OS->>Client: Reinicia aplicação
    Client->>Client: Executa Smoke Test de Saúde (porta 18741, status e ping)
    alt Smoke Test Falha (Crash ou Timeout 60s)
        Client->>Recovery: Aciona recuperação automática
        Recovery->>Recovery: Consulta recovery-journal.v1.json (tentativas < 1)
        Recovery->>Recovery: Restaura binários de previous/ para current/ (v2.0.0)
        Note over Recovery,DB: Banco de dados PRESERVADO sem alterações destrutivas
        Recovery->>OS: Reinicia com a versão estável v2.0.0
        Client->>Client: Smoke test passa na v2.0.0
        Client->>Client: Registra evento UPDATE_ROLLBACK_COMPLETED
    else Smoke Test Passa
        Client->>Client: Promove versão para INSTALLED_SUCCESSFULLY
        Client->>Recovery: Limpa staging/
    end
```

---

## 4. Proteção contra Loops de Reinicialização

- O Recovery Manager mantém um contador no arquivo `recovery-journal.v1.json`.
- É permitida **no máximo 1 tentativa automática de rollback**.
- Se mesmo após o rollback os binários continuarem sem responder, a aplicação entra em **Modo Seguro de Recuperação (SAFE_RECOVERY_MODE)** e exibe:
  > *"FALHA DE INICIALIZAÇÃO: A recuperação automática tentou restabelecer a versão anterior sem sucesso. Por favor, consulte os logs em `%LOCALAPPDATA%\KOVIAN\logs` ou acione o suporte técnico."*

---

## 5. Procedimento de Recuperação Manual (Disaster Recovery Controlado)

Se houver necessidade de restauração emergencial completa:
1. Pare os serviços locais do KOVIAN.
2. Inspecione o diretório de backups oficiais:
   `artifacts/private-install/backups/`
3. Execute o script oficial de conferência:
   ```powershell
   .\scripts\verify-kovian-postgres-backup.ps1 -BackupFile artifacts/private-install/backups/kovian_backup_latest.dump
   ```
4. Se autorizada a restauração, execute o procedimento detalhado no runbook `docs/DR_RUNBOOK.md`.
