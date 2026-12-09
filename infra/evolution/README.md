# Evolution API local para KOVIAN 2.0

Esta stack é somente para desenvolvimento/homologação local no Windows. A API escuta apenas em `127.0.0.1:8088`; PostgreSQL e Redis ficam em uma rede Docker privada e não publicam portas no host.

## Pré-requisitos
- Docker Desktop em execução.
- Arquivo `.env` local gerado automaticamente. Não versionar nem compartilhar esse arquivo.

## Comandos
```powershell
docker compose --project-directory . -f docker-compose.yml config --quiet
docker compose --project-directory . -f docker-compose.yml up -d
docker compose --project-directory . -f docker-compose.yml ps
docker compose --project-directory . -f docker-compose.yml logs -f evolution-api
docker compose --project-directory . -f docker-compose.yml down
```

Para preservar os dados, não use `down -v`. O endpoint local é `http://127.0.0.1:8088`. A página raiz pode responder com a versão/status da API; a documentação HTTP fica disponível conforme a versão instalada.

## Segurança e limites
- Segredos locais estão em `.env`, ignorado pelo Git.
- A chave da Evolution é injetada apenas no container da API; a senha do banco é mantida no serviço PostgreSQL e na URI de conexão.
- A API não é exposta à rede externa. Não encaminhe a porta 8088 ao roteador nem publique este compose diretamente em produção.
- Nenhuma instância WhatsApp é criada e nenhuma mensagem é enviada por esta preparação.
- Antes de produção, configurar HTTPS, domínio público estável, backups testados, monitoramento e política de retenção; avaliar Cloud API oficial da Meta para uso comercial.