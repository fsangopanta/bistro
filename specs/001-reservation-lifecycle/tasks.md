# Tasks: Ciclo de vida de una reserva en bistro

**Input**: Design documents from `/specs/001-reservation-lifecycle/`

**Prerequisites**: [plan.md](./plan.md), [spec.md](./spec.md), [research.md](./research.md), [data-model.md](./data-model.md), [contracts/](./contracts/), [quickstart.md](./quickstart.md), [constitución](../../.specify/memory/constitution.md)

**Tests**: incluidas. Aunque la spec no pide TDD, el plan aprobado y [quickstart.md](./quickstart.md#2-ejecutar-la-batería-de-pruebas) exigen `./mvnw test` y `./mvnw verify`, y los criterios SC-001 a SC-006 se verifican con pruebas automatizadas (decisión registrada en [research.md](./research.md#10-estrategia-de-pruebas)).

**Organización**: tareas agrupadas por historia de usuario para permitir implementación y prueba independientes. Rutas absolutas del repositorio: `src/main/java/com/bistro/...`, `src/test/java/com/bistro/...`, `specs/001-reservation-lifecycle/...`.

## Formato: `[ID] [P?] [Story] Descripción`

- **[P]**: puede ejecutarse en paralelo (archivos distintos, sin dependencias pendientes).
- **[Story]**: historia de usuario a la que pertenece la tarea (`US1`, `US2`, `US3`).
- Cada tarea indica rutas de archivo exactas y, cuando aplica, cita la restricción canónica en `data-model.md` como `data-model.md → Entidad.campo`.

---

## Phase 1: Setup (infraestructura compartida)

**Propósito**: inicializar el proyecto Maven y la estructura base.

- [X] T001 Crear `pom.xml` en la raíz con Spring Boot 4.2.0, Java 25, `spring-boot-starter-webmvc`, `spring-boot-starter-data-jpa`, `spring-boot-starter-validation`, MapStruct 1.6.3 con `annotationProcessorPaths`, Flyway, H2, `spring-boot-starter-test`, Testcontainers PostgreSQL y ArchUnit; añadir el wrapper `mvnw`.
- [X] T002 Crear la estructura de paquetes de [plan.md](./plan.md#source-code-repository-root) y la clase `src/main/java/com/bistro/BistroApplication.java`.
- [X] T003 [P] Configurar `src/main/resources/application.yml` (H2 `MODE=PostgreSQL`, Flyway, `ddl-auto=validate`, `spring.mvc.problemdetails.enabled=true`, perfiles dev/test) y `src/test/resources/application-test.yml`.
- [X] T004 [P] Crear `README.md` con prerrequisitos, comandos de arranque/pruebas y convención de commits `clase-NN-slug` exigida por la constitución.
- [X] T005 [P] Crear `.gitignore` para artefactos Maven, IDE y H2 locales.

---

## Phase 2: Foundational (prerrequisitos bloqueantes)

**Propósito**: esquema, entidades, repositorios, errores y utilidades compartidas por todas las historias.

**⚠️ CRÍTICO**: ninguna historia puede comenzar hasta completar esta fase.

- [X] T006 Crear `src/main/resources/db/migration/V1__init.sql` con las tablas `reservations`, `restaurant_tables` y `table_occupancies`, PK/FK, `UNIQUE`, `CHECK` e índice definidos en [data-model.md](./data-model.md#esquema-físico-y-mapeo); incluir las restricciones de `data-model.md → Reservation.code`, `Reservation.assignedTableId`, `RestaurantTable.label`, `TableOccupancy.tableId` y `TableOccupancy.slot`.
- [X] T007 [P] Implementar la entidad JPA `src/main/java/com/bistro/reservations/domain/Reservation.java` y el enum `ReservationStatus.java`, con métodos `confirm(Long tableId)` y `reject()` sin setters de estado; aplicar las restricciones de `data-model.md → Reservation.id`, `Reservation.code`, `Reservation.status` y `Reservation.assignedTableId`, y los invariantes de [data-model.md](./data-model.md#máquina-de-estados).
- [X] T008 [P] Implementar las entidades JPA `src/main/java/com/bistro/tables/domain/RestaurantTable.java` y `TableOccupancy.java` con las restricciones de `data-model.md → RestaurantTable.id`, `RestaurantTable.label`, `RestaurantTable.capacity`, `TableOccupancy.id`, `TableOccupancy.tableId`, `TableOccupancy.slot` y `TableOccupancy.reservationCode`.
- [X] T009 [P] Crear los repositorios Spring Data `src/main/java/com/bistro/reservations/repository/ReservationRepository.java` (incluye `findByCode`) y `src/main/java/com/bistro/tables/repository/RestaurantTableRepository.java` y `TableOccupancyRepository.java`; encapsular todo acceso JPA en esta capa.
- [X] T010 [P] Definir la API pública de `tables` en `src/main/java/com/bistro/tables/publicapi/TableAvailabilityPort.java` y `AvailableTable.java` (`record(Long tableId, int capacity, String label)`), sin exponer entidades JPA.
- [X] T011 [P] Implementar el manejo global de errores en `src/main/java/com/bistro/reservations/controller/GlobalExceptionHandler.java` y `src/main/java/com/bistro/reservations/dto/FieldErrorResponse.java`, con `ProblemDetail` (400 de validación, 404 `ReservationNotFoundException`, 500 neutral), `type` URIs y mensajes en español.
- [X] T012 [P] Implementar `src/main/java/com/bistro/reservations/domain/ReservationCodeGenerator.java` con `SecureRandom`, Base32 Crockford de 12 caracteres y reintento acotado ante colisión; respetar `data-model.md → Reservation.code`.
- [X] T013 [P] Crear `src/main/resources/data.sql` (mesas semilla de capacidades 2, 4 y 8, solo con `spring.sql.init.mode=embedded`) y `src/test/resources/fixtures/tables.sql`; respetar `data-model.md → RestaurantTable.capacity` y `RestaurantTable.label`.

**Checkpoint**: esquema, entidades, repositorios, errores y datos semilla listos.

---

## Phase 3: User Story 1 - Solicitar una reserva y obtener un código (Priority: P1) 🎯

**Goal**: exponer `POST /api/v1/reservations` con validación, código único y estado terminal; en esta fase la decisión es provisionalmente `REJECTED` hasta integrar disponibilidad en US2.

**Independent Test**: enviar una solicitud válida y comprobar `201`, código único de 12 caracteres y estado terminal; enviar datos inválidos y comprobar `400` sin crear reserva; enviar dos solicitudes y comprobar códigos distintos.

### Tests for User Story 1

- [X] T014 [P] [US1] Escribir `src/test/java/com/bistro/reservations/controller/ReservationControllerTest.java` con `@WebMvcTest` + MockMvc: `201` con `Location` y forma de `ReservationResponse`, `400` con `ProblemDetail.errors` en español y verificación de que el servicio no se invoca con entrada inválida; basarse en [contracts/reservations-api.md](./contracts/reservations-api.md).
- [X] T015 [P] [US1] Escribir `src/test/java/com/bistro/reservations/service/ReservationApplicationServiceTest.java`: creación en `PENDING` y transición terminal, unicidad de código y respuesta sin `PENDING`; debe fallar antes de T020.
- [X] T016 [P] [US1] Escribir `src/test/java/com/bistro/reservations/repository/ReservationRepositoryTest.java` con `@DataJpaTest`: persistencia de `Reservation` y colisión de `data-model.md → Reservation.code` rechazada por la BD.

### Implementation for User Story 1

- [X] T017 [P] [US1] Crear `src/main/java/com/bistro/reservations/dto/CreateReservationRequest.java` con `@NotBlank`, `@Email`, `@NotNull`, `@Future` y `@Min(1)` según `data-model.md → Reservation.customerName`, `Reservation.customerEmail`, `Reservation.reservationTime` y `Reservation.partySize`; crear `ReservationResponse.java` con `reservationCode`, `status`, `reservationTime`, `partySize` y `assignedTableId`, sin nombre ni email.
- [X] T018 [P] [US1] Crear los tipos de servicio `src/main/java/com/bistro/reservations/service/CreateReservationCommand.java` y `ReservationSummary.java` para desacoplar el DTO del dominio.
- [X] T019 [P] [US1] Implementar `src/main/java/com/bistro/reservations/mapper/ReservationMapper.java` con MapStruct (`componentModel = "spring"`): request → command y entidad → response; mapear `ReservationStatus` a `String`.
- [X] T020 [US1] Implementar `src/main/java/com/bistro/reservations/service/ReservationApplicationService.java` con `@Transactional`: normalizar `reservationTime` al minuto, generar código con reintento, crear la reserva en `PENDING` y persistirla, aplicar una decisión provisional `REJECTED` en un método privado `decide(...)` y devolver `ReservationSummary`; respetar los invariantes de `data-model.md → Reservation.status` y `Reservation.assignedTableId` (T030 sustituirá `decide`).
- [X] T021 [US1] Implementar `src/main/java/com/bistro/reservations/controller/ReservationController.java` con `POST /api/v1/reservations`, `@Valid`, `201 Created` y cabecera `Location: /api/v1/reservations/{code}`; depende de T017 y T020.
- [X] T022 [US1] Añadir la prueba de integración `src/test/java/com/bistro/integration/ReservationCreationIntegrationTest.java` con `@SpringBootTest` y H2: creación real, estado terminal persistido, código único y dos solicitudes con códigos distintos (SC-001).
- [X] T023 [US1] Añadir logging en español de la creación y del resultado provisional en `src/main/java/com/bistro/reservations/service/ReservationApplicationService.java` (`log.info`/`log.debug`), sin datos personales sensibles.

**Checkpoint**: US1 funcional de forma independiente (creación, validación, código y estado terminal).

---

## Phase 4: User Story 2 - Confirmar o rechazar según disponibilidad (Priority: P1) 🎯

**Goal**: evaluar mesas con capacidad suficiente para la franja, asignar exactamente una mesa y confirmar, o rechazar sin mesa; impedir la doble asignación en la misma franja.

**Independent Test**: con una mesa libre suficiente, la solicitud queda `CONFIRMED` con `assignedTableId`; sin mesa suficiente, queda `REJECTED` sin mesa; dos solicitudes que compiten por la misma mesa no comparten asignación.

### Tests for User Story 2

- [X] T024 [P] [US2] Escribir `src/test/java/com/bistro/reservations/service/ReservationAvailabilityTest.java`: mesa con `capacity >= partySize` → `CONFIRMED` y mesa asignada; sin mesa → `REJECTED` y `assignedTableId` nulo; nunca `CONFIRMED` sin mesa (`data-model.md → Reservation.assignedTableId`).
- [X] T025 [P] [US2] Escribir `src/test/java/com/bistro/tables/repository/TableAvailabilityRepositoryTest.java` con `@DataJpaTest`: consulta de candidatas por capacidad, unicidad de `data-model.md → TableOccupancy.tableId` + `TableOccupancy.slot` y de `data-model.md → Reservation.assignedTableId` + `Reservation.reservationTime`.
- [X] T026 [P] [US2] Escribir `src/test/java/com/bistro/integration/ConcurrentReservationIntegrationTest.java` con `@SpringBootTest` no transaccional, Testcontainers PostgreSQL, `ExecutorService(2)` y `CountDownLatch` (sin `Thread.sleep`): exactamente una de dos solicitudes simultáneas obtiene la mesa y la otra queda `REJECTED` (SC-004).
- [X] T027 [P] [US2] Escribir `src/test/java/com/bistro/reservations/controller/ReservationDecisionContractTest.java` con `@WebMvcTest`: cuerpos `CONFIRMED` con `assignedTableId` y `REJECTED` con `null`, ambos `201`, según [contracts/reservations-api.md](./contracts/reservations-api.md).

### Implementation for User Story 2

- [X] T028 [US2] Ampliar `src/main/java/com/bistro/tables/repository/RestaurantTableRepository.java` con una consulta `@Lock(PESSIMISTIC_WRITE)` de mesas `capacity >= partySize` ordenadas por `id`, y `TableOccupancyRepository.java` con la comprobación/inserción de ocupación por `(tableId, slot)`; respetar `data-model.md → RestaurantTable.capacity`, `TableOccupancy.tableId` y `TableOccupancy.slot`.
- [X] T029 [US2] Implementar `src/main/java/com/bistro/tables/service/TableAvailabilityService.java` para `TableAvailabilityPort.findAndHoldAvailableTable(slot, partySize)`: seleccionar la primera mesa libre con capacidad suficiente bajo bloqueo, crear `TableOccupancy` en la misma transacción y devolver `AvailableTable`; respetar `data-model.md → TableOccupancy.reservationCode` y la restricción única `(tableId, slot)`.
- [X] T030 [US2] Sustituir la decisión provisional de `decide(...)` en `src/main/java/com/bistro/reservations/service/ReservationApplicationService.java` por la llamada a `TableAvailabilityPort`: si hay mesa, `confirm(tableId)`; si no, `reject()`; mantener una sola transacción y persistir el estado terminal, respetando `data-model.md → Reservation.status` y `Reservation.assignedTableId` (depende de T029).
- [X] T031 [US2] Añadir logging en español de asignación y rechazo en `src/main/java/com/bistro/tables/service/TableAvailabilityService.java` y `src/main/java/com/bistro/reservations/service/ReservationApplicationService.java`, sin correo ni nombre del cliente.

**Checkpoint**: US1 y US2 funcionales; creación con decisión real y sin doble asignación.

---

## Phase 5: User Story 3 - Consultar el estado de una reserva (Priority: P2)

**Goal**: exponer `GET /api/v1/reservations/{reservationCode}` para devolver el estado actual y responder `404` si el código no existe.

**Independent Test**: crear una reserva, consultarla por su código y comprobar que devuelve el mismo estado terminal; consultar un código inexistente y comprobar `404` con `ProblemDetail`.

### Tests for User Story 3

- [X] T032 [P] [US3] Escribir `src/test/java/com/bistro/reservations/service/ReservationQueryServiceTest.java`: código existente devuelve resumen con el estado persistido; código inexistente devuelve `Optional.empty()`.
- [X] T033 [P] [US3] Escribir `src/test/java/com/bistro/reservations/controller/ReservationQueryControllerTest.java` con `@WebMvcTest`: `200` con el mismo cuerpo del contrato y `404` con `ProblemDetail` y título en español.

### Implementation for User Story 3

- [X] T034 [P] [US3] Implementar `src/main/java/com/bistro/reservations/service/ReservationQueryService.java` con `findByCode(String)` → `Optional<ReservationSummary>` usando `ReservationRepository.findByCode`; nunca devolver la entidad.
- [X] T035 [US3] Añadir `GET /api/v1/reservations/{reservationCode}` en `src/main/java/com/bistro/reservations/controller/ReservationController.java`: `200` con `ReservationResponse` o `ReservationNotFoundException` para que el advice devuelva `404`; depende de T034.
- [X] T036 [US3] Añadir `src/test/java/com/bistro/integration/ReservationQueryIntegrationTest.java`: crear una reserva y comprobar que `GET` devuelve exactamente el estado asignado (SC-002), más un código inexistente → `404`.

**Checkpoint**: las tres historias funcionan de forma independiente.

---

## Phase 6: Polish & Cross-Cutting Concerns

**Propósito**: verificaciones transversales, documentación y validación final.

- [X] T037 [P] Añadir `src/test/java/com/bistro/architecture/ArchitectureTest.java` con ArchUnit: controladores sin acceso a repositorios/entidades, servicios sin depender de la capa REST, anotaciones de validación solo en DTOs y sin dependencias de `reservations` hacia paquetes internos de `tables`.
- [X] T038 [P] Completar `README.md` con ejemplos de los endpoints, enlace a [quickstart.md](./quickstart.md) y comandos de pruebas; revisar que todos los mensajes y logs de la API estén en español.
- [X] T039 Ejecutar `./mvnw test` y `./mvnw verify` desde la raíz del repositorio (configuración en `pom.xml`; Docker disponible para Testcontainers); corregir cualquier fallo y confirmar SC-001 a SC-006.
- [X] T040 Ejecutar los escenarios de `specs/001-reservation-lifecycle/quickstart.md` contra la aplicación arrancada y registrar los resultados esperados/obtenidos.
- [X] T041 Revisar el historial de commits y normalizar los mensajes al formato `clase-NN-slug` exigido por la constitución antes de integrar.

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: sin dependencias; puede empezar de inmediato.
- **Foundational (Phase 2)**: depende de Setup; **bloquea** todas las historias.
- **User Stories (Phase 3+)**: dependen de Foundational.
  - **US1** puede empezar tras Foundational y no depende de otras historias.
  - **US2** depende de US1 (reutiliza `ReservationApplicationService`, la entidad y el endpoint de creación).
  - **US3** depende de US1 (necesita reservas persistidas y el código); puede ejecutarse en paralelo con US2.
- **Polish (Phase 6)**: depende de US1, US2 y US3.

### User Story Dependencies

- **US1 (P1)**: independiente tras Foundational.
- **US2 (P1)**: requiere la base de creación de US1; añade disponibilidad, asignación y concurrencia.
- **US3 (P2)**: requiere reservas creadas por US1; su API de consulta es independiente de US2.

### Within Each User Story

- Las pruebas se escriben primero y deben fallar antes de la implementación.
- Entidades/DTOs antes de servicios; servicios antes de controladores; controladores antes de la integración.
- Cada historia se valida en su checkpoint antes de pasar a la siguiente prioridad.

### Parallel Opportunities

- Setup: T003, T004 y T005 en paralelo tras T001/T002.
- Foundational: T007, T008, T010, T011, T012 y T013 en paralelo; T006 y T009 pueden solaparse con cuidado (T009 necesita T007/T008).
- US1: T014, T015 y T016 en paralelo; T017, T018 y T019 en paralelo; T020 → T021 → T022.
- US2: T024, T025, T026 y T027 en paralelo; T028 → T029 → T030; T031 al final.
- US3: T032 y T033 en paralelo; T034 → T035 → T036.
- Polish: T037 y T038 en paralelo; T039 → T040 → T041.

---

## Parallel Example: User Story 1

```bash
# Pruebas de US1 en paralelo
Task: "T014 @WebMvcTest de POST en src/test/java/com/bistro/reservations/controller/ReservationControllerTest.java"
Task: "T015 pruebas unitarias del servicio en src/test/java/com/bistro/reservations/service/ReservationApplicationServiceTest.java"
Task: "T016 @DataJpaTest de unicidad en src/test/java/com/bistro/reservations/repository/ReservationRepositoryTest.java"

# DTOs, command y mapper en paralelo
Task: "T017 DTOs en src/main/java/com/bistro/reservations/dto/"
Task: "T018 command/summary en src/main/java/com/bistro/reservations/service/"
Task: "T019 mapper MapStruct en src/main/java/com/bistro/reservations/mapper/ReservationMapper.java"
```

## Parallel Example: User Story 2

```bash
Task: "T024 pruebas de decisión en src/test/java/com/bistro/reservations/service/ReservationAvailabilityTest.java"
Task: "T025 pruebas de repositorio en src/test/java/com/bistro/tables/repository/TableAvailabilityRepositoryTest.java"
Task: "T026 prueba de concurrencia en src/test/java/com/bistro/integration/ConcurrentReservationIntegrationTest.java"
Task: "T027 prueba de contrato de decisión en src/test/java/com/bistro/reservations/controller/ReservationDecisionContractTest.java"
```

---

## Implementation Strategy

### MVP First (US1 + US2)

1. Completar Phase 1 (Setup) y Phase 2 (Foundational).
2. Implementar US1: creación, validación, código y estado terminal.
3. Implementar US2: disponibilidad, asignación y bloqueo.
4. **STOP y VALIDAR**: probar creación confirmada, rechazada y sin doble asignación.
5. Desplegar/demostrar si está listo.

> Aunque la plantilla sugiere US1 como MVP, US1 sola solo produce reservas rechazadas; como US2 también es P1 y completa la decisión real, el MVP útil es US1 + US2.

### Incremental Delivery

1. Setup + Foundational → base lista.
2. US1 → creación con código y estado terminal (provisionalmente rechazado).
3. US2 → decisión real y protección contra doble asignación (MVP).
4. US3 → consulta por código.
5. Polish → ArchUnit, README, pruebas completas y quickstart.

---

## Canonical Field Citations (data-model.md)

Cada campo restringido queda citado en al menos una tarea implementadora:

| Campo canónico | Tareas que lo citan |
|---|---|
| `Reservation.id` | T006, T007 |
| `Reservation.code` | T006, T007, T012, T016, T020 |
| `Reservation.customerName` | T007, T017 |
| `Reservation.customerEmail` | T007, T017 |
| `Reservation.reservationTime` | T007, T017, T020, T028 |
| `Reservation.partySize` | T007, T017 |
| `Reservation.status` | T006, T007, T020, T030 |
| `Reservation.assignedTableId` | T006, T007, T020, T024, T030 |
| `RestaurantTable.id` | T008 |
| `RestaurantTable.label` | T008, T013 |
| `RestaurantTable.capacity` | T008, T013, T028 |
| `TableOccupancy.id` | T008 |
| `TableOccupancy.tableId` | T006, T008, T028, T029 |
| `TableOccupancy.slot` | T006, T008, T028, T029 |
| `TableOccupancy.reservationCode` | T008, T029 |

**Verificación**: no hay campos restringidos sin cita; las tareas no contradicen las definiciones canónicas, solo añaden comportamiento (reintento de código, bloqueo pesimista y transacción única) documentado en [research.md](./research.md).

## Notes

- `[P]` = archivos distintos y sin dependencias pendientes; no paralelizar tareas que editan el mismo archivo.
- La etiqueta `[Story]` permite rastrear cada tarea hasta su historia y validarla de forma independiente.
- Verificar que las pruebas fallan antes de implementar; ejecutar `./mvnw test` al cerrar cada fase.
- Los commits deben seguir `clase-NN-slug` (constitución, principio V).
- Evitar tareas vagas, conflictos de archivo y dependencias cruzadas que rompan la independencia de las historias.
