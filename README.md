# Franchise Management API

API reactiva para gestionar una red de franquicias, sus sucursales y los productos de cada sucursal.
Construida con **Spring Boot 4 + WebFlux** sobre el **Scaffold Clean Architecture de Bancolombia**
(arquitectura multi-módulo), con persistencia en **DynamoDB** y despliegue en **AWS ECS Fargate**
mediante Terraform.

---

## Tabla de contenidos

- [Características](#características)
- [Arquitectura](#arquitectura)
- [Stack tecnológico](#stack-tecnológico)
- [Ejecución local](#ejecución-local)
- [Endpoints](#endpoints)
- [Swagger / OpenAPI](#swagger--openapi)
- [Pruebas](#pruebas)
- [Resiliencia (Circuit Breaker)](#resiliencia-circuit-breaker)
- [Observabilidad](#observabilidad)
- [Despliegue en la nube](#despliegue-en-la-nube)

---

## Características

- **Programación reactiva** con `Mono`/`Flux` (sin bloqueos; verificado con BlockHound).
- **Endpoints funcionales** con `RouterFunctions` + `Handlers` (no `@RestController`).
- **Manejo de errores en el dominio y el handler**: el cliente nunca ve detalles técnicos.
- **DynamoDB** como sistema de persistencia NoSQL (3 tablas con GSIs).
- **Circuit Breaker** (Resilience4j) por anotaciones sobre los adaptadores.
- **Documentación OpenAPI/Swagger** para los 9 endpoints.
- **Logs estructurados en JSON** (Logback + Logstash encoder) con tracing (Micrometer).

---

## Arquitectura

Estructura multi-módulo del scaffold de Bancolombia (Clean Architecture / Hexagonal):

```
domain/
├── model/        → Entidades (Franchise, Branch, Product, TopStockResult),
│                   gateways (puertos) y excepciones de negocio. Sin frameworks.
└── usecase/      → Casos de uso (FranchiseUseCase, BranchUseCase, ProductUseCase).
                    Solo lógica de negocio reactiva, sin dependencias técnicas.

infrastructure/
├── driven-adapters/
│   └── dynamodb-repository/  → Adaptadores DynamoDB (async enhanced client),
│                               mapeo MapStruct y Circuit Breaker.
└── entry-points/
    └── reactive-web/         → RouterRest + Handlers (WebFlux), DTOs,
                                GlobalErrorHandler, CORS y OpenAPI.

applications/
└── app-service/             → Ensamblado Spring Boot (MainApplication),
                                application.yaml, logback.xml y tests E2E.
```

**Regla de dependencias:** `model` y `usecase` no conocen frameworks; los adaptadores
implementan los gateways del dominio. Las reglas se verifican con **ArchUnit** en cada build.

---

## Stack tecnológico

| Capa | Tecnología |
|------|-----------|
| Lenguaje / Runtime | Java 25 |
| Framework | Spring Boot 4.0.5 + WebFlux (reactivo) |
| Persistencia | AWS DynamoDB (SDK v2, async enhanced client) |
| Documentación | springdoc-openapi (Swagger UI) |
| Resiliencia | Resilience4j (Circuit Breaker + Reactor) |
| Observabilidad | Micrometer Tracing (OTel) + Prometheus + Logback JSON |
| Build | Gradle (multi-módulo, plugin Clean Architecture 4.4.1) |
| Pruebas | JUnit 5, Testcontainers (LocalStack), jqwik, Pitest, ArchUnit |
| Empaquetado | Docker (multi-stage) |
| IaC / Cloud | Terraform → AWS ECR + ECS Fargate + ALB |

---

## Ejecución local

No necesitas Java ni AWS instalados: todo corre en Docker. Ver también [LOCAL_SETUP.md](LOCAL_SETUP.md).

### Requisitos

- Docker 24+ y Docker Compose 2.x

### Levantar todo

```bash
docker compose up --build
```

Esto arranca en orden:

1. **DynamoDB Local** en el puerto `8000`.
2. **dynamodb-init** — crea las tablas `franchises`, `branches` y `products` con sus GSIs.
3. **franchise-api** — compila el JAR (dentro de la imagen) y arranca en el puerto `8080`.

> La primera vez tarda unos minutos (descarga dependencias de Gradle y la imagen de Java).

### Verificar

```bash
curl http://localhost:8080/actuator/health
# {"status":"UP"}
```

### Apagar

```bash
docker compose down
```

---

## Endpoints

Base URL local: `http://localhost:8080`

| Método   | Ruta                                              | Descripción                             |
|----------|---------------------------------------------------|-----------------------------------------|
| `POST`   | `/api/v1/franchises`                              | Crear franquicia                        |
| `PATCH`  | `/api/v1/franchises/{franchiseId}`                | Actualizar nombre de franquicia         |
| `GET`    | `/api/v1/franchises/{franchiseId}/top-products`   | Producto con mayor stock por sucursal   |
| `POST`   | `/api/v1/franchises/{franchiseId}/branches`       | Agregar sucursal a una franquicia       |
| `PATCH`  | `/api/v1/branches/{branchId}`                     | Actualizar nombre de sucursal           |
| `POST`   | `/api/v1/branches/{branchId}/products`            | Agregar producto a una sucursal         |
| `DELETE` | `/api/v1/branches/{branchId}/products/{productId}`| Eliminar producto de una sucursal       |
| `PATCH`  | `/api/v1/products/{productId}/stock`              | Actualizar stock de producto            |
| `PATCH`  | `/api/v1/products/{productId}`                    | Actualizar nombre de producto           |

### Ejemplo

```bash
# Crear franquicia
curl -X POST http://localhost:8080/api/v1/franchises \
  -H "Content-Type: application/json" \
  -d '{"name":"Acme Corp"}'
```

También se incluyen colecciones Postman en la raíz del repositorio
(`Franchise_Management_API—E2E.postman_collection.json` y `…—Dev.postman_collection.json`).

---

## Swagger / OpenAPI

Con la aplicación corriendo:

```
http://localhost:8080/swagger-ui.html
http://localhost:8080/v3/api-docs
```

---

## Pruebas

```bash
# Suite completa (unitarias + integración + ArchUnit)
./gradlew clean build -x pitest

# Solo integración E2E contra DynamoDB (Testcontainers + LocalStack; requiere Docker)
./gradlew :app-service:test

# Pruebas de mutación sobre los casos de uso
./gradlew :usecase:pitest
```

- **Unitarias** de los casos de uso con cobertura de mutación (Pitest) > 90 %.
- **Integración E2E**: 13 escenarios ordenados que recorren los 9 endpoints + casos de error,
  levantando DynamoDB en un contenedor LocalStack.
- **ArchUnit**: valida las reglas de Clean Architecture en cada build (0 violaciones).

---

## Resiliencia (Circuit Breaker)

Los adaptadores de DynamoDB usan `@CircuitBreaker(name = "dynamodb", fallbackMethod = …)`.
Cuando se acumulan fallos técnicos el circuito se abre y devuelve `503` con un mensaje
controlado (`DATABASE_UNAVAILABLE`). Los parámetros se configuran por variables de entorno
(ver `application.yaml`):

| Variable | Default | Descripción |
|----------|---------|-------------|
| `SCAFFOLD_FAILURE_RATE_THRESHOLD` | 50 | % de errores que abre el circuito |
| `SCAFFOLD_SLIDING_WINDOW_SIZE` | 5 | Tamaño de la ventana de métricas |
| `SCAFFOLD_WAIT_DURATION_OPEN_STATE` | 25s | Tiempo en estado OPEN antes de HALF_OPEN |
| `SCAFFOLD_PERMITTED_CALLS_HALF_OPEN_STATE` | 3 | Llamadas permitidas en HALF_OPEN |

Solo las `TechnicalException` cuentan para abrir el circuito; las `BusinessException`
(400/404) se ignoran.

---

## Observabilidad

- **Logs JSON** estructurados (Logback + Logstash encoder), campo `application: franchise-api`.
- **Tracing** con Micrometer (OpenTelemetry), sampling 100 % en local.
- **Métricas** Prometheus en `/actuator/prometheus`.
- **Health** (incluye estado del circuito) en `/actuator/health`.

---

## Despliegue en la nube

La infraestructura como código vive en el repositorio **`franchise-iac`** (Terraform):

- **Módulos:** `networking`, `dynamodb`, `ecr`, `ecs`, `alb`, `iam`.
- **Entornos:** dev, staging y production.
- **Flujo:** los workflows de `.github/workflows/` construyen la imagen Docker, la publican
  en **ECR** y actualizan el servicio de **ECS Fargate**, expuesto tras un **ALB**.

| Workflow | Disparador | Destino |
|----------|-----------|---------|
| `ci.yml` | PR a `develop`/`staging`/`production` | Tests + cobertura |
| `cd-dev.yml` | push a `develop` | ECS dev |
| `cd-staging.yml` | push a `staging` | ECS staging |
| `cd-production.yml` | push a `production` | ECS production |
