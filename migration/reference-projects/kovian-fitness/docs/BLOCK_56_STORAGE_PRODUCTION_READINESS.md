# Block 56 — Storage Production Readiness

Data: 2026-09-20

## Objetivo

Transformar o object storage já implementado no projeto em uma dependência observável para homologação e produção, sem criar outro mecanismo de arquivos.

## Implementação

Foi adicionado o health indicator `objectStorage`.

Ele verifica:

- provider configurado;
- endpoint;
- credenciais;
- bucket configurado;
- existência do bucket;
- conectividade com o endpoint S3/R2.

Estados:

- UNKNOWN: storage ainda não foi configurado no ambiente;
- DOWN: configuração existe, mas o bucket/conexão não está operacional;
- UP: bucket configurado e acessível.

## Segurança

Nenhuma credencial é retornada pelo health endpoint.

O health check informa somente metadados operacionais necessários para diagnóstico.

Os arquivos continuam fora do Spring Boot. O backend permanece responsável por autorização, metadados e URLs presignadas.

## Arquitetura

A cadeia permanece:

PostgreSQL → metadados

R2/S3 → binários

Spring Boot → autorização + presign + confirmação + download temporário

Browser → upload/download direto do object storage

## Configuração

O projeto já possui:

STORAGE_PROVIDER
STORAGE_ENDPOINT
STORAGE_REGION
STORAGE_ACCESS_KEY
STORAGE_SECRET_KEY
STORAGE_BUCKET
STORAGE_PRESIGNED_MINUTES
STORAGE_MAX_UPLOAD_BYTES
STORAGE_AUTO_CREATE_BUCKET

O ambiente de produção precisa fornecer esses valores.

## Critério de prontidão

Antes de produção:

1. criar o bucket;
2. configurar credenciais com menor privilégio necessário;
3. configurar CORS do bucket para o domínio do frontend;
4. configurar as variáveis no ambiente de deploy;
5. verificar `/actuator/health`;
6. confirmar `objectStorage=UP`;
7. testar presigned upload;
8. testar complete;
9. testar download temporário;
10. testar exclusão;
11. confirmar que arquivos privados não são acessíveis por URL pública permanente.

## Resultado

O storage agora participa também do monitoramento operacional da aplicação.

Nenhuma nova tabela ou sistema paralelo de arquivos foi criado.

Ainda não é possível declarar o storage de produção como conectado sem as credenciais/bucket do ambiente operacional.
