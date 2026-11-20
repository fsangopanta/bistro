# Implementation Plan: Ciclo de vida de una reserva en bistro

**Branch**: `001-reservation-lifecycle` | **Date**: 2026-11-20 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/001-reservation-lifecycle/spec.md`

**Note**: This template is filled in by the `/speckit.plan` command; its definition describes the execution workflow.

## Summary

Backend HTTP que registra solicitudes de reserva, evalúa la disponibilidad de mesas para la franja solicitada y devuelve de forma inmediata y terminal un código público con estado `CONFIRMED` (con una mesa asignada) o `REJECTED` (sin mesa), permitiendo además consultar el estado por código. Se implementa como monolito modular Java 25 / Spring Boot 4.2 con capas `controller`/`service`/`repository`, validación en DTOs, mapeo con MapStruct, errores `ProblemDetail` (RFC 7807) y bloqueo pesimista de mesas dentro de una única transacción. Las decisiones y alternativas se detallan en [research.md](./research.md).

## Technical Context

**Language/Version**: Java 25 LTS

**Primary Dependencies**: Spring Boot 4.2.0 (`spring-boot-starter-webmvc`, `spring-boot-starter-data-jpa`, `spring-boot-starter-validation`), MapStruct 1.6.3, Flyway, H2 (runtime), Testcontainers y ArchUnit (test); Maven con `annotationProcessorPaths`, sin Lombok

**Storage**: H2 en memoria (`MODE=PostgreSQL`) para desarrollo y pruebas rápidas; PostgreSQL vía Testcontainers para la prueba de concurrencia/CI y para producción. Esquema versionado con Flyway en `db/migration`, Hibernate `ddl-auto=validate`; mesas semilla (capacidades 2/4/8) solo en perfiles embebidos o migración de datos del entorno

**Testing**: JUnit 5 + Mockito (servicio), `@WebMvcTest` + MockMvc con el advice (contrato HTTP), `@DataJpaTest` sobre H2 (consultas y restricciones), `@SpringBootTest` + Testcontainers PostgreSQL con `CountDownLatch` (doble asignación) y una clase ArchUnit pequeña para fronteras de capas

**Target Platform**: Servidor JVM, único artefacto ejecutable Spring Boot (Linux/container, JDK 25); puerto HTTP 8080 por defecto

**Project Type**: web-service (API HTTP REST; no existe interfaz gráfica y los endpoints son el contrato observable)

**Performance Goals**: Sin objetivos numéricos acordados: la spec excluye explícitamente latencia, concurrencia y volumen. Se verifica el comportamiento funcional mediante SC-001 a SC-006 y la prueba determinista de asignación única.

**Constraints**: Sin autenticación; un único restaurante; franja definida por fecha+hora local normalizada al minuto; decisión inmediata y terminal (`CONFIRMED`/`REJECTED`); una mesa como máximo por reserva; mesas preexistentes (fuera de alcance su gestión); sin cancelación, reprogramación, lista de espera, notificaciones, pagos, menú ni pedidos; obligaciones de la constitución: capas separadas, DTOs, MapStruct, `ProblemDetail` en español, endpoints `/api/v1/`, identificadores en inglés, mensajes en español y commits `clase-NN-slug`

**Scale/Scope**: Un restaurante, mesas semilla de capacidades 2/4/8, una franja por fecha y hora exacta, una reserva por solicitud. Sin métricas de volumen, concurrencia objetivo ni tamaño de datos: la arquitectura monolítica y transaccional es suficiente para el alcance definido.

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

### Verificación inicial (pre-investigación)

| Principio | Verificación previa | Estado inicial |
|---|---|---|
| I. Calidad y separación por capas | Controlador HTTP, servicio de negocio y repositorio de datos separados | PASS (pendiente de diseño) |
| II. Errores y validación | DTO con Bean Validation; `@RestControllerAdvice` + `ProblemDetail` en español; entidades sin validación de entrada | PASS (pendiente de diseño) |
| III. Arquitectura modular monolítica | Paquetes `reservations`, `tables`, `notifications`; acceso entre módulos por interfaces públicas. Notificaciones excluidas por spec | REVISAR en Phase 1 |
| IV. Convenciones de código e interfaces | Inglés en identificadores, español en mensajes, `/api/v1/`, DTOs, MapStruct, entidades confinadas | PASS (pendiente de diseño) |
| V. Convenciones de repositorio | Commits `clase-NN-slug` y `README.md` de arranque | PASS (pendiente de diseño) |
| Stack | Java, Spring MVC, Spring Data JPA, Bean Validation y MapStruct | PASS |

### Re-evaluación post-diseño

| Principio | Evidencia en el diseño | Estado |
|---|---|---|
| I. Capas SOLID | `ReservationController` solo HTTP; `ReservationApplicationService`/`ReservationQueryService` contienen la decisión; `ReservationRepository` y repositorios de `tables` encapsulan JPA; `TableAvailabilityPort` abstrae la disponibilidad. Pruebas separadas por capa | PASS |
| II. Errores y validación | `@Valid` + `@NotBlank`/`@Email`/`@Future`/`@Min(1)` únicamente en `CreateReservationRequest`; `GlobalExceptionHandler` global con `ProblemDetail` (400/404/500), `errors` por campo en español y type URIs estables; las guardas de la entidad son invariantes de estado, no validación de entrada | PASS |
| III. Monolito modular | Un único artefacto Spring Boot; `reservations` y `tables` con dominio, repositorio e interfaces públicas; `tables.publicapi.TableAvailabilityPort` es el único acceso desde `reservations`, usando tipos JDK y `AvailableTable` (nunca entidades JPA). `notifications` se omite por alcance con desviación justificada y enmienda propuesta en [Complexity Tracking](#complexity-tracking) | PASS (desviación documentada) |
| IV. Convenciones | Identificadores en inglés, mensajes/logs/excepciones en español; rutas `/api/v1/`; DTOs de request/response; MapStruct; entidades JPA no salen de su módulo; `reservationCode` y estados como cadenas en el contrato | PASS |
| V. Repositorio | `README.md` con arranque y pruebas se entrega con la implementación; la guía [quickstart.md](./quickstart.md) incluye los comandos; los commits deben usar `clase-NN-slug` | PASS |
| Stack y dependencias | Java 25, Spring Boot 4.2 (MVC/JPA/Validation), MapStruct 1.6.3, según [research.md](./research.md) | PASS |

**Resultado del gate**: todos los principios cumplidos. La única desviación (módulo `notifications` no creado) está justificada por el alcance de la spec y acompañada de una propuesta de enmienda; no hay violaciones sin justificar.

## Project Structure

### Documentation (this feature)

```text
specs/001-reservation-lifecycle/
├── plan.md              # This file (/speckit.plan command output)
├── research.md          # Phase 0 output (/speckit.plan command)
├── data-model.md        # Phase 1 output (/speckit.plan command)
├── quickstart.md        # Phase 1 output (/speckit.plan command)
├── contracts/           # Phase 1 output (/speckit.plan command)
│   ├── reservations-api.md
│   └── openapi.yaml
└── tasks.md             # Phase 2 output (/speckit.tasks command - NOT created by /speckit.plan)
```

### Source Code (repository root)

```text
pom.xml
mvnw
src/main/java/com/bistro/
├── BistroApplication.java
├── reservations/
│   ├── controller/       ReservationController, GlobalExceptionHandler
│   ├── dto/              CreateReservationRequest, ReservationResponse, FieldErrorResponse
│   ├── mapper/           ReservationMapper (MapStruct)
│   ├── service/          ReservationApplicationService, ReservationQueryService,
│   │                     CreateReservationCommand, ReservationSummary
│   ├── domain/           Reservation, ReservationStatus, ReservationCodeGenerator,
│   │                     ReservationNotFoundException
│   └── repository/       ReservationRepository (Spring Data JPA)
├── tables/
│   ├── publicapi/        TableAvailabilityPort, AvailableTable
│   ├── service/          TableAvailabilityService
│   ├── domain/           RestaurantTable, TableOccupancy
│   └── repository/       RestaurantTableRepository, TableOccupancyRepository
└── notifications/        NO CREAR en esta feature (ver Complexity Tracking)
src/main/resources/
├── application.yml
├── data.sql              # mesas semilla, solo spring.sql.init.mode=embedded
└── db/migration/V1__init.sql
src/test/java/com/bistro/
├── reservations/         servicios, WebMvcTest, ArchUnit
├── tables/               repositorios (@DataJpaTest)
└── integration/          Testcontainers + carrera por la misma mesa
README.md
```

**Structure Decision**: Proyecto único de tipo web-service con paquetes por módulo de dominio, según la constitución. No se propone frontend ni aplicación móvil. El `RestControllerAdvice` global se ubica temporalmente en la capa REST de `reservations`, único módulo con endpoints; se extraería a un paquete técnico compartido solo si aparece un segundo módulo HTTP. El detalle de entidades, índices y restricciones está en [data-model.md](./data-model.md).

## Complexity Tracking

| Violation | Why Needed | Simpler Alternative Rejected Because |
|---|---|---|
| Módulo `notifications` no se crea en esta feature (Principio III) | La spec excluye explícitamente el envío de notificaciones; no existe ningún evento ni requisito que justifique dominio, repositorio ni interfaz pública propios | Crear un `NotificationPort` vacío sería código especulativo y no verificable; implementar notificaciones reales excede el alcance acordado |

**Propuesta de enmienda (MINOR,Principio III)**: precisar que los módulos obligatorios son `reservations` y `tables`, y que `notifications` (o cualquier módulo futuro) se crea únicamente cuando exista un requisito que lo justifique, debiendo cumplir entonces la misma regla de dominio, repositorio e interfaz pública. **Plan de migración**: ninguno, porque no existe código previo que migrar. Requiere aprobación del equipo según la gobernanza de la constitución.
