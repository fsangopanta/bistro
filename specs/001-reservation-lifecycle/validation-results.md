# Resultados de validación

**Feature**: [spec.md](./spec.md) | **Fecha**: 2026-11-20 | **Entorno**: Linux (WSL 2), JDK 25.0.5.1, Maven 3.9.11 (wrapper), sin Docker.

## Pruebas automatizadas

| Comando | Resultado |
|---|---|
| `./mvnw test` | 28 pruebas ejecutadas, 0 fallos, 0 errores. |
| `./mvnw verify` | 28 pruebas de `test` correctas; `ConcurrentReservationIntegrationTest` omitida porque Docker no está disponible en el entorno local. |

La prueba de concurrencia está configurada con Testcontainers PostgreSQL y
`@Testcontainers(disabledWithoutDocker = true)`. En un entorno con Docker se ejecuta en la fase
`verify` y comprueba que exactamente una de dos solicitudes simultáneas obtiene la mesa (SC-004).

## Escenarios de quickstart ejecutados contra la aplicación arrancada

| Escenario | Esperado | Obtenido |
|---|---|---|
| POST `partySize=4` en `2026-12-15T19:30` | `201`, `CONFIRMED`, mesa asignada, código de 12 caracteres | `201`, `CONFIRMED`, `assignedTableId: 2`, código `R3AXNW0B22VG` |
| POST `partySize=12` en la misma franja | `201`, `REJECTED`, `assignedTableId: null` | `201`, `REJECTED`, `assignedTableId: null` |
| Dos POST `partySize=8` en la misma franja | Una `CONFIRMED` con mesa y otra `REJECTED` sin mesa | Primera `CONFIRMED` con `assignedTableId: 3`; segunda `REJECTED` con `null` |
| GET del código confirmado | `200`, mismo estado que en la creación | `200`, `CONFIRMED`, misma mesa |
| GET del código rechazado | `200`, mismo estado que en la creación | `200`, `REJECTED`, `assignedTableId: null` |
| GET de código inexistente | `404` con `ProblemDetail` y título en español | `404 application/problem+json`, `Reserva no encontrada` |
| POST inválido | `400` con `ProblemDetail.errors` en español y sin crear reserva | `400 application/problem+json`, cuatro errores de campo en español |

Los resultados coinciden con [quickstart.md](./quickstart.md) y con
[contracts/reservations-api.md](./contracts/reservations-api.md).

## Adaptaciones técnicas respecto al plan

1. **Flyway y orden de inicialización en Spring Boot 4.2**: se omitió
   `spring.jpa.defer-datasource-initialization=true`. En Boot 4.2 esa propiedad hace que el
   `EntityManagerFactory` deje de depender de los inicializadores de base de datos, por lo que
   Hibernate (`ddl-auto=validate`) se ejecutaba antes que Flyway y fallaba con
   `missing table [reservations]`. Sin la propiedad, Flyway migra antes de la validación y
   `data.sql` se carga después de Flyway; el arranque y las pruebas lo verifican.
2. **Flyway 12 + H2**: se habilitó `spring.flyway.community-db-support-enabled=true` porque H2
   pertenece a las bases de datos comunitarias de Flyway 12. PostgreSQL no requiere ese ajuste.
3. **Puerto de disponibilidad**: `TableAvailabilityPort.findAndHoldAvailableTable` recibe también
   el `reservationCode` además de `slot` y `partySize`. Es necesario para persistir
   `TableOccupancy.reservationCode`, que es `NOT NULL` según
   [data-model.md](./data-model.md#tableoccupancy-módulo-tables), sin acoplar `tables` al
   repositorio de `reservations`.
4. **Transacción de disponibilidad**: `TableAvailabilityService` usa `@Transactional` con la
   propagación por defecto (`REQUIRED`) en lugar de `MANDATORY`. Al invocarse desde
   `ReservationApplicationService` se une a la transacción existente, por lo que el bloqueo
   pesimista y la decisión siguen siendo atómicos, y además el método puede probarse de forma
   aislada sin un contexto transaccional previo.
5. **Historial de commits**: los tres commits previos a la implementación se conservan sin
   reescritura para no alterar el historial remoto, según decisión del equipo. La entrega de la
   funcionalidad se registra con el formato `clase-NN-slug` exigido por la constitución.

