---
name: spring-boot-conventions
description: "Spring Boot 4.x / Java 21+ project conventions and mandatory architectural rules. Auto-loads when working with Spring Boot, Java, or Maven/Gradle projects. Enforces constructor injection, records for DTOs, JPA entities without Lombok, RESTful controllers, RFC 9457 Problem Details errors, Flyway/Liquibase migrations, database-agnostic Spring Data JPA, and OpenAPI 3.1 documentation."
license: MIT
metadata:
  author: physiocare
---

# Spring Boot 4.x & Java 21+ Architecture Conventions

This skill provides architectural guidelines and coding conventions for building Spring Boot 4.x REST API backends in Java 21+.

## Key Architectural Principles

1. **Java 21 Modern Syntax**: Use `record` for DTOs/Events/Commands (never JPA entities), pattern matching in `switch`, text blocks for multi-line strings/SQL, and Virtual Threads (`spring.threads.virtual.enabled=true`).
2. **No Lombok**: Do not use Lombok (`@Data`, `@Getter`, `@AllArgsConstructor`). Use Java standard features: Java `record`s for immutable data, constructor property assignment for classes, and explicit getters/setters when mutable entities are required.
3. **Explicit Constructor Injection**: Use `public MyService(DependencyA depA, DependencyB depB)` for spring-managed beans. Omit `@Autowired` on single constructors. Never use field injection (`@Autowired private MyService service`).
4. **Database Agnostic Spring Data JPA**: Write ANSI SQL / JPQL / Spring Data repository methods that run unchanged on MySQL, PostgreSQL, or Oracle. Avoid database-specific dialects or stored procedures in application queries.
5. **REST API Standards & RFC 9457**: Return standard HTTP status codes (200 OK, 201 Created, 204 No Content, 400 Bad Request, 401 Unauthorized, 403 Forbidden, 404 Not Found, 409 Conflict, 422 Unprocessable Entity, 500 Internal Error). Use `ProblemDetail` (Spring 6+/Boot 3+) for structured error responses.
6. **Stateless JWT Security**: Secure endpoints with Spring Security 7 stateless OAuth2 Resource Server / JWT filter chains. Method-level security with `@PreAuthorize("hasAuthority('...')")`.
7. **Database Migrations**: Manage relational schemas using Flyway (`src/main/resources/db/migration/V1__schema.sql`) with vendor-agnostic ANSI SQL data types.

## Rule Index

- Architecture & Component Structure: `rules/architecture.md`
- DTOs, Records & Immutability: `rules/dtos-records.md`
- Error Handling & RFC 9457 Problem Details: `rules/error-handling.md`
- Controllers & REST API Design: `rules/controllers.md`
