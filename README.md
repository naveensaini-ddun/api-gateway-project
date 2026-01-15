# api-gateway-project

Multi-module Spring Boot project demonstrating a production-ready API Gateway with JWT security, rate limiting, circuit breaker pattern, response caching, and centralized logging.

## Modules
- **api-gateway** – Central gateway handling routing, security, rate limiting, caching, circuit breaker, and logging
- **user-service** – User management service
- **order-service** – Order management service
- **product-service** – Product catalog service

## Features
- JWT Authentication & Authorization
- Rate Limiting
- Circuit Breaker (Resilience4j)
- Response Caching
- Centralized Request/Response Logging (SLF4J)
- Microservices Architecture

## Tech Stack
- Java, Spring Boot, Spring Cloud Gateway
- Gradle (Multi-module)
- Redis (for caching / rate limiting)
- Resilience4j
- JWT
- SLF4J

## Running the Services

Run each module individually:

```bash
./gradlew :api-gateway:bootRun
./gradlew :user-service:bootRun
./gradlew :order-service:bootRun
./gradlew :product-service:bootRun
