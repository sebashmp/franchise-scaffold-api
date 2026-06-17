# Franchise Management API — Guía de ejecución local

API reactiva para gestión de franquicias construida con **Spring Boot 4 + WebFlux + DynamoDB**,
sobre el **Scaffold Clean Architecture de Bancolombia** (multi-módulo). Despliegue en AWS ECS Fargate.

Esta guía permite a cualquier persona **(1) correr la aplicación** y **(2) ejecutar todas las pruebas**
desde cero. Todos los comandos están verificados.

---

## 1. Requisitos previos

| Herramienta    | Versión | Para qué                                  | Verificación             |
|----------------|---------|-------------------------------------------|--------------------------|
| Docker         | 24+     | Correr la app y las pruebas de integración| `docker --version`       |
| Docker Compose | 2.x     | Levantar el stack local                   | `docker compose version` |
| Git            | 2.x     | Clonar el repositorio                     | `git --version`          |
| JDK 25 *(opcional)* | Temurin 25 | Correr Gradle/pruebas sin Docker     | `java -version`          |

> **Para solo correr la app y probar los endpoints NO necesitas Java**: el JAR se compila dentro
> de la imagen Docker. Java 25 solo hace falta si quieres ejecutar `./gradlew` directamente en tu
> máquina (sección 3).

> **Docker debe estar corriendo** para las pruebas de integración: usan Testcontainers + LocalStack,
> que levantan un DynamoDB efímero en un contenedor.

---

## 1.bis. Todo en WSL con `make` (recomendado)

Todo el flujo —app, pruebas unitarias, de integración, de mutación y Postman— corre dentro de
**WSL**, sin depender de herramientas instaladas en Windows. Hay un `Makefile` que actúa como
único punto de entrada:

```bash
make help        # lista los targets
make run         # levanta app + DynamoDB Local (docker compose)
make build       # compila + pruebas unit + integración + ArchUnit (sin mutación)
make unit        # solo pruebas unitarias
make it          # solo pruebas de integración E2E
make mutation    # pruebas de mutación (pitest)
make postman     # corre la colección E2E con newman (requiere 'make run' activo)
make verify      # gate completo: build + mutación
make stop        # detiene y limpia el stack
```

- Los targets de Gradle cargan **SDKMAN/JDK 25** automáticamente (no necesitas exportar `JAVA_HOME`).
- Los targets de Docker (`run`, `postman`) usan el daemon de Docker integrado en WSL.

**Desde Windows** (PowerShell/CMD/IDE) puedes invocarlos sin abrir una terminal WSL aparte:

```powershell
wsl bash -lic "cd /mnt/c/Users/<tu-usuario>/.../app-scaffold && make build"
```

> El resto de la guía detalla cada comando por separado (útil si no quieres usar `make`).

---

## 2. Correr la aplicación

Levanta DynamoDB Local + la aplicación con un solo comando, desde la raíz del repositorio:

```bash
docker compose up --build          # o:  make run
```

Esto ejecuta, en orden:

1. **dynamodb-local** — DynamoDB en memoria en el puerto `8000`.
2. **dynamodb-init** — crea las 3 tablas (`franchises`, `branches`, `products`) con sus GSIs y termina.
3. **franchise-api** — compila el JAR (`:app-service:bootJar`) dentro de la imagen y arranca Spring
   Boot en el puerto `8080`. El contenedor expone un `healthcheck` sobre `/actuator/health`.

> La primera vez tarda ~4-5 minutos (descarga dependencias de Gradle y compila el proyecto).
> Las siguientes son más rápidas gracias al cache de capas de Docker.

### Verificar que está arriba

```bash
curl http://localhost:8080/actuator/health
# {"status":"UP"}
```

O revisar el estado del contenedor:

```bash
docker compose ps          # franchise-api debe figurar como "healthy"
```

### Detener

```bash
docker compose down -v      # -v elimina también el volumen efímero de DynamoDB
```

---

## 3. Correr la app sin Docker (opcional)

Requiere **JDK 25** y un DynamoDB Local escuchando en `:8000` (puedes levantarlo solo con
`docker compose up dynamodb-local dynamodb-init`).

```bash
export DYNAMODB_ENDPOINT=http://localhost:8000
export AWS_REGION=us-east-1
export AWS_ACCESS_KEY_ID=local
export AWS_SECRET_ACCESS_KEY=local
./gradlew :app-service:bootRun
```

---

## 4. Ejecutar las pruebas

> Requiere **JDK 25** y **Docker corriendo** (las pruebas de integración levantan LocalStack).

### Suite completa (unitarias + integración + ArchUnit)

```bash
./gradlew clean build -x pitest          # o:  make build
```

Incluye:
- **Pruebas unitarias** de los casos de uso (dominio).
- **Pruebas de integración E2E** (`FranchiseApiIntegrationTest`): 13 escenarios ordenados que
  recorren los 9 endpoints + casos de error, contra un DynamoDB real en LocalStack (Testcontainers).
- **ArchUnit**: valida las reglas de Clean Architecture (0 violaciones).

### Solo las pruebas de integración

```bash
./gradlew :app-service:test          # o:  make it
```

### Pruebas de mutación (cobertura de los casos de uso)

```bash
./gradlew :usecase:pitest            # o:  make mutation
# Reporte HTML en: domain/usecase/build/reports/pitest/
```

### Reportes generados

| Reporte | Ubicación |
|---------|-----------|
| Resultados de pruebas | `**/build/reports/tests/test/index.html` |
| Cobertura (Jacoco) | `**/build/reports/jacoco/` |
| Mutación (Pitest) | `domain/usecase/build/reports/pitest/` |
| Issues ArchUnit | `applications/app-service/build/issues.json` (vacío = sin violaciones) |

> **Nota sobre JAVA_HOME:** si usas SDKMAN/WSL, asegúrate de que `JAVA_HOME` apunte al JDK 25
> antes de invocar Gradle, p. ej.:
> `export JAVA_HOME=$HOME/.sdkman/candidates/java/25.0.2-tem`

---

## 5. Probar los endpoints con Postman (colección E2E)

En la raíz del repo se incluyen dos colecciones:

| Archivo                                                  | baseUrl                  |
|----------------------------------------------------------|--------------------------|
| `Franchise_Management_API—E2E.postman_collection.json`   | `http://localhost:8080`  |
| `Franchise_Management_API—Dev.postman_collection.json`   | ALB de AWS (entorno dev) |

La colección **E2E** ejecuta el flujo completo (crear franquicia → sucursales → productos →
actualizar stock/nombre → eliminar → reporte top-stock → casos de error 400/404). Los scripts
encadenan los IDs automáticamente, así que debe correrse **en orden**.

### Opción A — newman containerizado (recomendado, sin instalar nada)

Con el stack arriba (`docker compose up` / `make run`), el atajo es:

```bash
make postman
```

Equivale a ejecutar newman en la misma red de Docker para que alcance la app por su nombre de
servicio `app`:

```bash
docker run --rm \
  --network app-scaffold_default \
  -v "$PWD/Franchise_Management_API—E2E.postman_collection.json:/etc/newman/e2e.json" \
  postman/newman:alpine \
  run /etc/newman/e2e.json --env-var baseUrl=http://app:8080
```

> El nombre de la red (`app-scaffold_default`) se deriva del nombre de la carpeta del proyecto.
> Verifícalo con `docker network ls` si tu carpeta tiene otro nombre.

Resultado esperado: **28 requests, 59 assertions, 0 failures**.

### Opción B — newman nativo

Con Node instalado y el stack arriba, apuntando a `localhost:8080`:

```bash
npm install -g newman
newman run "Franchise_Management_API—E2E.postman_collection.json"
```

### Opción C — Postman (GUI)

1. **Import** → seleccionar `Franchise_Management_API—E2E.postman_collection.json`.
2. Ejecutar la colección **en orden** con el Collection Runner.

---

## 6. Endpoints

Base URL local: `http://localhost:8080`

| Método   | Ruta                                              | Descripción                          |
|----------|---------------------------------------------------|--------------------------------------|
| `POST`   | `/api/v1/franchises`                              | Crear franquicia                     |
| `PATCH`  | `/api/v1/franchises/{franchiseId}`                | Actualizar nombre de franquicia      |
| `GET`    | `/api/v1/franchises/{franchiseId}/top-products`   | Producto con mayor stock por sucursal|
| `POST`   | `/api/v1/franchises/{franchiseId}/branches`       | Agregar sucursal a franquicia        |
| `PATCH`  | `/api/v1/branches/{branchId}`                     | Actualizar nombre de sucursal        |
| `POST`   | `/api/v1/branches/{branchId}/products`            | Agregar producto a sucursal          |
| `DELETE` | `/api/v1/branches/{branchId}/products/{productId}`| Eliminar producto de sucursal        |
| `PATCH`  | `/api/v1/products/{productId}/stock`              | Actualizar stock de producto         |
| `PATCH`  | `/api/v1/products/{productId}`                    | Actualizar nombre de producto        |

### Ejemplo rápido (curl)

```bash
curl -X POST http://localhost:8080/api/v1/franchises \
  -H "Content-Type: application/json" \
  -d '{"name":"Acme Corp"}'
```

---

## 7. Swagger / OpenAPI

Con la aplicación corriendo:

```
http://localhost:8080/swagger-ui.html
http://localhost:8080/v3/api-docs
```

---

## 8. Solución de problemas

| Síntoma | Causa / Solución |
|---------|------------------|
| `docker compose up` falla compilando | Asegúrate de tener Docker con suficiente memoria (4 GB+). La primera build descarga todas las dependencias de Gradle. |
| Pruebas de integración fallan al iniciar | Docker no está corriendo: Testcontainers necesita el daemon activo. |
| `newman` no resuelve `http://app:8080` | El stack no está arriba o el nombre de la red no es `app-scaffold_default`; revisa `docker network ls`. |
| Puerto `8080`/`8000` ocupado | Detén otros servicios o cambia el mapeo de puertos en `docker-compose.yml`. |
