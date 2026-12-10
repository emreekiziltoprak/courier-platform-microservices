COMPOSE = docker compose -f deploy/compose/docker-compose.yml

.PHONY: up down reset ps logs

# Start Kafka, Kafka UI and Postgres in the background
up:
	$(COMPOSE) up -d

# Stop the containers, keep the data
down:
	$(COMPOSE) down

# Delete all data and start from scratch (Postgres runs init/*.sql again)
reset:
	$(COMPOSE) down -v
	$(COMPOSE) up -d

# Show running containers
ps:
	$(COMPOSE) ps

# Follow the logs (Ctrl+C to stop). One service only: make logs s=postgres
logs:
	$(COMPOSE) logs -f $(s)
