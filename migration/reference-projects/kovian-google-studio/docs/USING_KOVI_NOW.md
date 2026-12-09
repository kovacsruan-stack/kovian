# Como usar o KOVI agora

## 1. Subir localmente

```bash
cd kovian/dev
cp .env.example .env
make validate
make up
```

A interface do KOVI fica em:
- http://localhost:3000/app/

n8n:
- http://localhost:5678/

## 2. Começar pela conversa

Selecione:
- **KOVI Assistant** para uso geral do ecossistema.
- **KOVI DEV** para evolução de código e manutenção dos repositórios.
- **KOVI Research** para pesquisa e análise.
- **KOVI Automation** para integrações externas.

## 3. KOVI DEV

Peça diretamente algo como:

> Analise o KOVI AI, encontre os principais pontos que impedem ele de evoluir sozinho dentro das regras de segurança e implemente o próximo bloco completo.

O agente deve:
1. inspecionar o repositório;
2. consultar testes e arquitetura;
3. criar/atualizar uma tarefa de desenvolvimento;
4. propor mudanças;
5. pedir confirmação antes de alterações protegidas;
6. criar branch/commit de forma atômica;
7. verificar localmente quando o modo local estiver habilitado;
8. consultar CI;
9. corrigir falhas dentro do limite de ciclos;
10. entregar um PR de revisão.

Nenhuma dessas etapas dá acesso direto aos bancos dos produtos.
