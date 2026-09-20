COMPOSE=docker compose --env-file .env -f docker-compose.yml
.PHONY: up infra apps platform down restart status logs test test-local validate build smoke clean backup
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
validate:
	@test -f .env || (echo "Missing dev/.env. Run: cp .env.example .env" && exit 1)
	@test -d ../../kovi-ai && test -d ../../kovian-finance && test -d ../../kovian-fitness
	$(COMPOSE) config -q
build:
	$(COMPOSE) --profile apps build
test:
	cd ../../kovian-finance && ./mvnw test
	cd ../../kovian-fitness && ./mvnw test
	cd ../../kovi-ai && npm run check
smoke:
	bash smoke-local.sh
test-local:
	cd ../../kovian-finance && ./mvnw test
	cd ../../kovian-fitness && ./mvnw test
	cd ../../kovi-ai && npm run check
	$(COMPOSE) config -q
clean:
	$(COMPOSE) --profile apps --profile platform down -v
backup:
	mkdir -p backups
	docker exec $$(docker compose -f docker-compose.yml ps -q postgres) pg_dump -U kovian -d kovian > backups/kovian.sql
