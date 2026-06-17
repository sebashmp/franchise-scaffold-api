# Franchise API — entrypoint único para correr todo en WSL
# Uso: make <target>   (ver `make help`)
#
# Requisitos en WSL: Docker, y JDK 25 vía SDKMAN (default ya configurado).
# Los targets de Gradle cargan SDKMAN automáticamente si `java` no está en el PATH.

SHELL := /bin/bash
.ONESHELL:
.DEFAULT_GOAL := help

# Carga el JDK 25 de SDKMAN solo si java no está ya disponible (p. ej. shell interactivo)
define JAVA_SETUP
if ! command -v java >/dev/null 2>&1; then \
  export SDKMAN_DIR="$$HOME/.sdkman"; \
  source "$$SDKMAN_DIR/bin/sdkman-init.sh" >/dev/null 2>&1; \
fi
endef

NETWORK := $(shell basename "$(CURDIR)")_default
E2E_COLLECTION := Franchise_Management_API—E2E.postman_collection.json

.PHONY: help run stop logs build test unit it mutation postman verify

help: ## Muestra esta ayuda
	@grep -E '^[a-zA-Z_-]+:.*?## .*$$' $(MAKEFILE_LIST) \
	  | awk 'BEGIN{FS=":.*?## "}{printf "  \033[36m%-10s\033[0m %s\n", $$1, $$2}'

run: ## Levanta la app + DynamoDB Local (docker compose, en primer plano)
	docker compose up --build

stop: ## Detiene y limpia el stack (contenedores, red y volumen)
	docker compose down -v --remove-orphans

logs: ## Sigue los logs de la app
	docker compose logs -f app

build: ## Compila + pruebas (unit + integración) + ArchUnit, sin mutación
	@$(JAVA_SETUP)
	./gradlew clean build -x pitest

test: build ## Alias de 'build' (suite completa sin mutación)

unit: ## Solo pruebas unitarias de los casos de uso
	@$(JAVA_SETUP)
	./gradlew :usecase:test

it: ## Solo pruebas de integración E2E (requiere Docker)
	@$(JAVA_SETUP)
	./gradlew :app-service:test

mutation: ## Pruebas de mutación (pitest) sobre los casos de uso
	@$(JAVA_SETUP)
	./gradlew :usecase:pitest

postman: ## Corre la colección Postman E2E con newman (Docker). Requiere 'make run' activo en otra terminal
	docker run --rm --network $(NETWORK) \
	  -v "$(CURDIR)/$(E2E_COLLECTION):/etc/newman/e2e.json" \
	  postman/newman:alpine \
	  run /etc/newman/e2e.json --env-var baseUrl=http://app:8080

verify: ## Gate completo: build + mutación
	@$(JAVA_SETUP)
	./gradlew clean build :usecase:pitest
