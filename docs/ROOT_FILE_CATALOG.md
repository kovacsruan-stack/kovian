# Catálogo dos arquivos da raiz

| Arquivo | Finalidade |
|---|---|
| `.dockerignore` | Define exclusões do contexto de build Docker. |
| `.env.example` | Modelo de variáveis de ambiente com placeholders fictícios. |
| `.gitignore` | Arquivos locais/temporários ignorados pelo Git. |
| `AGENTS.md` | Instruções para colaboradores e agentes. |
| `Dockerfile` | Build da imagem da aplicação definida na raiz. |
| `ECOSYSTEM_TARGET_ARCHITECTURE.md` | Arquitetura-alvo e fronteiras do ecossistema. |
| `PROJECT_EVOLUTION.md` | Histórico narrativo; confirmar datas e evidências antes de reutilizar status. |
| `README.md` | Apresentação principal e porta de entrada. |
| `README.pt-BR.md` | Apresentação em português brasileiro. |
| `README.en.md` | Apresentação em inglês. |
| `SECURITY.md` | Política de reporte e orientação de segurança. |
| `TEAM_RK_REFERENCE_MATRIX.md` | Matriz de referências dos projetos Team RK. |
| `cloudrun-service.yaml` | Configuração declarativa de serviço Cloud Run. |
| `index.html` | Documento HTML de entrada do frontend Vite. |
| `metadata.json` | Metadados auxiliares do projeto. |
| `package.json` | Scripts, dependências e metadados npm. |
| `package-lock.json` | Árvore resolvida de dependências npm. |
| `render.yaml` | Blueprint de serviço/infraestrutura Render. |
| `tsconfig.json` | Configuração do compilador TypeScript. |
| `vercel.json` | Configuração Vercel de build/roteamento. |
| `vite.config.ts` | Configuração do servidor e build Vite. |

## Cuidados

Mantenha `.env.example` sem valores reais, não versione tokens/certificados/dumps/backups, não edite lockfiles manualmente para contornar falhas e confira variáveis, portas, build context e destino antes de alterar configurações de deploy.
