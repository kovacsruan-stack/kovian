# KOVIAN 2.0 — Processo de Publicação e Release

**Data**: 2026-11-08  
**Projeto**: KOVIAN 2.0  
**Destino Inicial**: Studio RK — Curvelo/MG  
**Canal Inicial**: `BETA`  

---

## 1. Ciclo de Vida Formal de Releases

Nenhuma versão do KOVIAN pode ser enviada ao cliente sem cumprir os 9 estágios de governança:

```mermaid
stateDiagram-v2
    [*] --> DRAFT: Criar release com SemVer
    DRAFT --> BUILDING: Iniciar compilação CI/CD
    BUILDING --> TESTING: Compilação concluída
    TESTING --> READY_FOR_REVIEW: 100% testes aprovados
    READY_FOR_REVIEW --> APPROVED: Revisão técnica e changelog
    APPROVED --> PUBLISHED: Minisign assinado e manifesto gerado
    PUBLISHED --> SUSPENDED: Contenção de incidentes (imediata)
    SUSPENDED --> PUBLISHED: Incidente resolvido
    PUBLISHED --> WITHDRAWN: Versão revogada
    PUBLISHED --> ARCHIVED: Superada por versões posteriores
```

---

## 2. Como Publicar uma Release no Canal BETA

### Passo 1: Validação do Código e Testes
No branch de trabalho ou tag correspondente:
```powershell
npm run check             # Valida TypeScript, Vite build e 293 testes
.\scripts\run-postgres-integration.ps1 # Valida 291 testes no backend Java com PostgreSQL 16
```

### Passo 2: Registro do Rascunho da Release
Via endpoint de administração `/api/platform/releases` ou PowerShell:
```json
{
  "version": "2.0.1",
  "channel": "BETA",
  "targetSchemaVersion": 36,
  "minSchemaVersion": 34,
  "minClientVersion": "2.0.0",
  "mandatory": false,
  "releaseNotes": "Release homologada para Studio RK com Update Center nativo",
  "changelogJson": {
    "changes": ["Update Center nativo com canal BETA", "Módulo de Responsáveis e Funcional Kids"],
    "fixes": ["Correção de sincronização DPAPI", "Isolamento RLS reforçado"]
  }
}
```

### Passo 3: Geração dos Artefatos e Assinatura Minisign
No ambiente seguro de CI/CD:
```powershell
# Compilação do executável e instalador MSI/NSIS
npx tauri build --config src-tauri/tauri.conf.json

# Assinatura Minisign do artefato
node scripts/tauri-signature-tool.mjs sign `
  src-tauri/target/release/bundle/kovian_2.0.1_x64_en-US.msi.zip `
  $env:TAURI_SIGNING_PRIVATE_KEY
```

### Passo 4: Geração do Manifesto Autenticado
```powershell
node scripts/generate-update-manifest.mjs `
  --version 2.0.1 `
  --channel BETA `
  --artifactPath src-tauri/target/release/bundle/kovian_2.0.1_x64_en-US.msi.zip `
  --signaturePath src-tauri/target/release/bundle/kovian_2.0.1_x64_en-US.msi.zip.sig `
  --publicKey $env:KOVIAN_UPDATER_PUBLIC_KEY `
  --outputPath artifacts/releases/latest-beta.json
```

### Passo 5: Publicação e Disponibilização no Catálogo
O Release Manager promove a release para `PUBLISHED`:
- A release passa a responder na rota `/api/updates/check?channel=BETA`.
- O cliente desktop do Studio RK detecta a atualização em seu próximo ciclo de consulta.
