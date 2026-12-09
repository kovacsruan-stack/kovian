# Macrobloco 8 — Knowledge Engine Foundation 1.0

## Direção correta do roadmap

Após a auditoria do Master Roadmap, o próximo domínio oficial não é um novo subbloco de execução. O roadmap principal aponta para a **Fase 1 — Knowledge Engine / IA 2.0**.

A execução recente fechou hardening e consistência do ciclo de treino. Agora o produto inicia a fundação do conhecimento científico que alimentará Retrieval/RAG, Safety Engine e IA contextual.

## Implementado

### Fonte
`knowledge_sources`
- título;
- tipo de fonte;
- autores;
- ano;
- publisher;
- URL;
- licença;
- descrição;
- estado ativo.

### Documento
`knowledge_documents`
- vínculo obrigatório com a fonte;
- título;
- tipo;
- versão;
- hash de conteúdo;
- resumo;
- estado ativo.

### Chunk / evidência
`knowledge_chunks`
- documento de origem;
- índice estável do chunk;
- conteúdo;
- páginas;
- conceito;
- nível de evidência;
- aplicabilidade;
- limitações;
- texto de citação;
- estado ativo.

A citação permanece ligada ao conteúdo de origem, evitando que a IA trate conhecimento sem proveniência.

### Relações
`knowledge_relations`
- chunk de origem;
- chunk de destino;
- tipo da relação;
- justificativa;
- unicidade da relação;
- bloqueio de auto-relação.

Isso prepara o Evidence Graph sem criar um segundo banco de conhecimento.

## API

Criado `/api/v1/knowledge` para:
- cadastrar fontes;
- listar fontes;
- cadastrar documentos;
- listar documentos por fonte;
- cadastrar chunks;
- listar chunks por documento;
- filtrar conceito;
- buscar conteúdo textual;
- criar relações;
- consultar relações de um chunk.

A escrita e consulta operacional estão restritas a ADMIN/TRAINER.

## Integridade

V162 cria:
- FKs fonte → documento;
- FKs documento → chunk;
- FKs chunk → relação;
- unicidade documento + índice do chunk;
- unicidade origem + destino + tipo de relação;
- proibição de relação de um chunk consigo mesmo;
- índices de navegação.

## Regra arquitetural

O Knowledge Engine é a fonte de verdade de conhecimento/proveniência.

Ele não prescreve treino, não substitui a biblioteca de exercícios, não publica recomendações de IA e não altera Student 360.

Fluxo alvo:

**Fonte → Documento → Chunk/Evidência → Relação → Retrieval → Safety → IA → Recomendação → revisão humana**

## Próxima evolução

O próximo domínio da Fase 1 deve expandir esta fundação para:
- Evidence Graph estruturado;
- aplicabilidade por população/contexto;
- qualidade e versionamento do conhecimento;
- retrieval semântico/híbrido;
- integração controlada com IA.
