COMPOSE=docker compose --env-file .env -f docker-compose.yml
.PHONY: up infra apps platform down restart status logs test build clean backup
up: infra apps platform
infra:
	$(COMPOSE) up -d postgres redis
apps:
	$(COMPOSE) --profile apps up -d --build
platform:
	$(COMPOSE) --profile platform up -d
down:
	$(COMPOSE) --profile apps --profile platform down
restart:
	$(COMPOSE) --profile apps --profile platform up -d --build --force-recreate
status:
	$(COMPOSE) ps
logs:
	$(COMPOSE) --profile apps --profile platform logs -f --tail=200
build:
	$(COMPOSE) --profile apps build
test:
	cd ../kovian-finance && mvn test
	cd ../kovian-fitness && mvn test
	cd ../kovi-ai && npm run check
clean:
	$(COMPOSE) --profile apps --profile platform down -v
backup:
	mkdir -p backups
	docker exec $$(docker compose -f docker-compose.yml ps -q postgres) pg_dump -U kovian -d kovian > backups/kovian.sql