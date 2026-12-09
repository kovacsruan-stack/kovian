# KOVIAN Fitness — Movement Intelligence Specification

## Objetivo
Recuperar a principal capacidade distintiva do benchmark Shiva2806/FitHub sem transformar KOVIAN Fitness em um sistema de diagnóstico clínico: análise de movimento por câmera, contagem de repetições, amplitude de movimento e feedback técnico contextual.

## Boundary
- KOVIAN Fitness continua sendo a fonte de verdade para exercícios, prescrição, execução e histórico.
- KOVI AI pode interpretar resultados e gerar recomendações, mas não recebe vídeo bruto por padrão.
- O cliente deve consentir explicitamente com uso de câmera e processamento de vídeo.
- Resultados de visão computacional devem ser tratados como estimativas, não como diagnóstico médico.
- Qualquer recomendação que altere prescrição permanece sujeita ao fluxo Fitness: recomendação -> revisão -> aprovação -> publicação/ativação.

## Pipeline alvo
Camera -> Pose Runtime -> Landmark Normalization -> Movement Segment -> Exercise Classifier -> Rep Counter -> ROM/Tempo -> Technique Signals -> Session Evidence

### Camada 1 — captura
- getUserMedia apenas após ação explícita do usuário.
- Indicador persistente de câmera ativa.
- Nenhum upload automático do vídeo completo.
- Encerramento explícito da câmera ao sair do player.

### Camada 2 — pose
Interface abstrata para permitir MediaPipe Tasks ou outro runtime compatível sem acoplar o domínio ao fornecedor:
- PoseFrame
- NormalizedLandmark
- PoseSequence
- PoseRuntimeAdapter

### Camada 3 — sinais determinísticos
Primeiros sinais suportados:
- repetição estimada;
- fase concêntrica/excêntrica;
- tempo sob tensão aproximado;
- amplitude angular por articulação;
- estabilidade do tronco;
- assimetria simples quando houver landmarks suficientes.

### Camada 4 — regras de exercício
Cada exercício poderá declarar em ai_metadata/configuração governada:
- landmarks necessários;
- articulações relevantes;
- ângulos de referência;
- tolerâncias;
- máquina de estados da repetição;
- sinais de coaching permitidos.

Não usar um prompt do modelo para contar repetições ou calcular ângulos que podem ser determinados de forma algorítmica.

## Segurança e privacidade
- Processamento local no navegador é o caminho preferencial para vídeo.
- Persistir somente métricas/eventos mínimos necessários para evolução e auditoria.
- Vídeo bruto não deve ser persistido sem uma finalidade explícita, consentimento e política de retenção correspondente.
- Dados de câmera e biometria devem seguir a governança de privacidade do produto.
- Falha do runtime de pose deve degradar para execução manual, nunca bloquear o treino.

## Integração com Workout Player
1. Usuário inicia o exercício.
2. Player solicita consentimento para análise de movimento quando habilitada.
3. Pose runtime inicia e publica frames normalizados.
4. Exercise Movement Policy transforma landmarks em sinais.
5. Rep/ROM/tempo são exibidos como estimativas.
6. Eventos relevantes são anexados à execução do exercício.
7. Ao finalizar, apenas o resumo necessário é persistido.
8. KOVI pode consultar o resumo por contrato federado, sem receber o vídeo bruto.

## Estratégia de entrega
### Fase A — infraestrutura
- adapter de pose;
- tipos compartilhados;
- feature flag;
- telemetria de runtime;
- consentimento e lifecycle de câmera.

### Fase B — exercícios-piloto
Começar com padrões de movimento de baixa ambiguidade, por exemplo:
- agachamento;
- flexão de braço;
- rosca direta.

Cada piloto precisa de testes com sequências sintéticas antes de qualquer uso real.

### Fase C — feedback
- feedback curto e acionável;
- cooldown para evitar spam;
- limiar de confiança;
- opção de ignorar feedback;
- revisão humana para qualquer mudança de prescrição.

### Fase D — expansão
- mais exercícios;
- câmera lateral/frontal;
- calibração por equipamento;
- métricas de consistência;
- comparação longitudinal.

## Critérios de conclusão
- zero vídeo enviado sem consentimento explícito;
- runtime pode iniciar/parar sem vazamento de câmera;
- contagem determinística passa suíte de sequências sintéticas;
- métricas possuem unidade, confiança e origem;
- Workout Player funciona sem o runtime de pose;
- KOVI acessa somente o resumo governado;
- auditoria registra consentimento, runtime, versão de regra e resultado.