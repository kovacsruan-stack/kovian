# Block 59 — Production Quality Gate: Storage

Este bloco transforma parte importante do hardening de storage em testes automatizados.

## Cobertura adicionada

### Upload/presign

Os testes garantem que a camada de storage rejeita antes de criar metadata ou chamar o provedor:

- tipo de objeto desconhecido;
- arquivo acima de `STORAGE_MAX_UPLOAD_BYTES`;
- documento com MIME não permitido;
- vídeo enviado com MIME que não é vídeo;
- imagem enviada com MIME que não é imagem.

Também existe uma proteção explícita para o limite máximo configurado.

### Health check

O `ObjectStorageHealthIndicator` passa a ter cobertura para:

- storage sem endpoint/credenciais → `UNKNOWN`;
- bucket inexistente → `DOWN`;
- bucket acessível → `UP`;
- falha de comunicação → `DOWN`.

## Segurança preservada

O teste não cria nenhum novo domínio de arquivos.

A autorização continua concentrada no `ObjectStorageServiceImpl`, que valida unidade de negócio e acesso ao aluno antes das operações protegidas.

## Limitação importante

A validação de MIME feita pelo backend protege o metadata/presign, mas não é inspeção criptográfica do conteúdo binário. O objeto real é validado novamente no `completeUpload` pelo tamanho e Content-Type retornados pelo storage. Inspeção de magic bytes/antivírus pode ser adicionada posteriormente caso o produto passe a aceitar arquivos de maior risco.

## Execução

Os testes foram adicionados ao repositório, mas este ambiente não possui um runner CI exposto para confirmar o resultado. Portanto, não declarar `mvn test` como aprovado sem execução real.
