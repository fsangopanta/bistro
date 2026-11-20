# Research: Ciclo de vida de una reserva en bistro

**Feature**: [spec.md](./spec.md) | **Branch**: `001-reservation-lifecycle` | **Fecha**: 2026-11-20

**Propósito**: resolver todos los puntos `NEEDS CLARIFICATION` del contexto técnico del plan y fijar las decisiones de diseño de Phase 1. El repositorio está vacío (sin build, sin fuentes), por lo que todas las decisiones son de nueva creación y están limitadas por la [constitución](../../.specify/memory/constitution.md).

## Puntos resueltos

| Contexto técnico (NEEDS CLARIFICATION) | Decisión | Sección |
|---|---|---|
| Versión de Java | Java 25 LTS | [1](#1-stack-y-versiones) |
| Versión de Spring Boot y dependencias | Spring Boot 4.2.0 (Spring MVC, Data JPA, Bean Validation, MapStruct 1.6.3) | [1](#1-stack-y-versiones) |
| Herramienta de build y procesamiento de anotaciones | Maven + `annotationProcessorPaths` para MapStruct, sin Lombok | [2](#2-herramienta-de-build-y-procesamiento-de-anotaciones) |
| Storage | H2 (modo PostgreSQL) para desarrollo y pruebas rápidas; PostgreSQL para integración/CI y producción; Flyway para el esquema | [3](#3-persistencia-y-esquema) |
| Testing | JUnit 5/Mockito, `@WebMvcTest` + MockMvc, `@DataJpaTest`, `@SpringBootTest` + Testcontainers para concurrencia, una clase ArchUnit pequeña | [10](#10-estrategia-de-pruebas) |
| Target platform | Servidor JVM, único artefacto Spring Boot; JDK 25 en contenedor/host Linux | [11](#11-plataforma-rendimiento-y-escala) |
| Performance goals | Sin SLO numéricos: la spec los excluye explícitamente; se mide el comportamiento funcional (SC-001 a SC-006) | [11](#11-plataforma-rendimiento-y-escala) |
| Scale/scope | Un restaurante, mesas preexistentes, franja = fecha+hora normalizada; sin métricas de volumen ni concurrencia objetivo | [11](#11-plataforma-rendimiento-y-escala) |

Decisiones de dominio que no eran `NEEDS CLARIFICATION` pero condicionan el diseño: semántica de franja ([6](#6-semántica-de-franja-y-tipo-temporal)), máquina de estados ([7](#7-máquina-de-estados-e-invariantes)), frontera de módulos ([8](#8-fronteras-de-módulo)), contrato HTTP ([9](#9-contrato-http-dtos-y-errores)).

---

## 1. Stack y versiones

**Decision**: Java 25 LTS y Spring Boot 4.2.0 (Spring Framework 7.1.x, Spring Data JPA 2026.1.x, Hibernate 7.4.x, Hibernate Validator 9.1.x, H2 2.5.x). Usar `spring-boot-starter-webmvc` en lugar de `spring-boot-starter-web` (deprecado en Boot 4.x). MapStruct 1.6.3 fijado explícitamente.

**Rationale**: Java 25 es la versión LTS vigente con soporte prolongado; Boot 4.2 es la línea GA actual y compatible con Java 25. La constitución obliga a Spring MVC, Spring Data JPA, Bean Validation y MapStruct, todos cubiertos por starter/BOM. Fijar MapStruct evita mezclar versions inestables (1.7.x es beta).

**Alternatives considered**: Java 21 LTS + Boot 3.5.x (compatible y conservador, pero deja de lado la línea actual en un proyecto nuevo); Java 27 (GA pero no LTS); Boot 4.1/4.0 parches (misma línea, menos recientes); MapStruct 1.7.0.Beta (inestable).

## 2. Herramienta de build y procesamiento de anotaciones

**Decision**: Maven con `spring-boot-starter-parent` 4.2.0, `java.version=25`, wrapper `mvnw`, y configuración explícita de `annotationProcessorPaths` con `mapstruct-processor` 1.6.3. No incluir Lombok. Usar exclusivamente el namespace `jakarta.*`.

**Rationale**: Un único módulo no justifica Gradle; el parent POM gestiona versiones y el plugin de compilador permite controlar el orden del procesador de MapStruct. Lombok añadiría un segundo procesador que muta el AST y requires `lombok-mapstruct-binding`, sin beneficio para DTOs pequeños. Boot 3.x/4.x solo exponen `jakarta.*`.

**Alternatives considered**: Gradle Kotlin DSL (más configuración para el mismo resultado); BOM sin parent (más trabajo manual); `spring-boot-starter-web` deprecado; Lombok + binding (más superficie de incompatibilidad con Java 25).

## 3. Persistencia y esquema

**Decision**: H2 en memoria con `MODE=PostgreSQL` para desarrollo y pruebas unitarias/de capa; PostgreSQL vía Testcontainers para la prueba de concurrencia y CI; perfil de producción con PostgreSQL. Esquema versionado con Flyway (`db/migration`), Hibernate con `ddl-auto=validate`. Datos iniciales de mesas mediante `data.sql` solo con `spring.sql.init.mode=embedded` y `spring.jpa.defer-datasource-initialization=true`; en PostgreSQL las mesas se cargan por migración de datos del entorno.

Modelo relacional:

- `reservations`: `id` BIGINT PK, `code` VARCHAR(12) UNIQUE NOT NULL, `customer_name`, `customer_email`, `reservation_time` TIMESTAMP NOT NULL, `party_size` INT NOT NULL, `status` VARCHAR NOT NULL, `assigned_table_id` BIGINT NULL FK.
- `restaurant_tables`: `id` BIGINT PK, `label` VARCHAR UNIQUE NOT NULL, `capacity` INT NOT NULL.
- `table_occupancies`: `id` BIGINT PK, `table_id` BIGINT NOT NULL, `slot` TIMESTAMP NOT NULL, `reservation_code` VARCHAR NOT NULL, UNIQUE (`table_id`, `slot`).
- Restricciones: `UNIQUE (assigned_table_id, reservation_time)` en `reservations` (los NULL de reservas rechazadas no colisionan en H2/PostgreSQL), `CHECK` de coherencia `status='CONFIRMED' ↔ assigned_table_id IS NOT NULL` y `status='REJECTED' ↔ assigned_table_id IS NULL`, índice por (`reservation_time`, `assigned_table_id`).

**Rationale**: H2 sin Docker permite arrancar y probar de inmediato, mientras Flyway mantiene un único esquema versionado y PostgreSQL mode reduce diferencias de dialecto. La asignación se modela como FK anulable (muchas reservas → una mesa), no como tabla de unión. `table_occupancies` pertenece al módulo `tables` y es la fuente autoritativa de disponibilidad; `assigned_table_id` es la referencia pública en `reservations`. Ambas se escriben en la misma transacción, por lo que no se puede confirmar una reserva sin su ocupación (y viceversa). El `CHECK` impide estados incoherentes ante errores de código.

**Alternatives considered**: H2 en archivo (deriva de estado entre ejecuciones), Testcontainers para desarrollo diario (exige Docker), H2 en producción (oculta diferencias de dialecto), tabla de unión para asignación (complejidad extra), `NULLS NOT DISTINCT`/columnas generadas (dependientes de PostgreSQL 15+ o innecesarias), `ddl-auto=update` (esquema implícito y no reproducible).

## 4. Concurrencia y doble asignación

**Decision**: Dentro de una única transacción `@Transactional` en el servicio de `reservations`, el puerto público de `tables` bloquea las mesas candidatas con `PESSIMISTIC_WRITE`, ordenadas por `id`, comprueba/no ocupa la franja y devuelve la primera mesa libre; el servicio escribe el estado terminal. La restricción `UNIQUE` de occupancies y de `assigned_table_id` actúa como respaldo. Sin `REQUIRES_NEW`.

**Rationale**: El bloqueo por fila de mesa serializa las solicitudes que compiten por la misma franja bajo READ COMMITTED en H2 y PostgreSQL; el orden determinista evita interbloqueos. Es la forma más simple de garantizar SC-004 (cero mesas asignadas dos veces) sin lógica de reintento en el dominio. El bloqueo es grueso (bloquea la mesa para todas las franjas), aceptable dado el alcance actual.

**Alternatives considered**: `@Version` optimista (requiere reintentos y no garantiza a nivel BD), `SERIALIZABLE` (reintentos y comportamiento distinto entre motores), `synchronized` en JVM (falla con varias instancias), solo restricción `UNIQUE` sin bloqueo (obligaría a gestionar violaciones y reintentos en el servicio).

## 5. Identificador público de reserva

**Decision**: Código de 12 caracteres en Base32 Crockford (sin I/L/O/U), generado con `SecureRandom`, en mayúsculas y seguro para URL; índice único en `reservations.code`. En caso de colisión se regenera con reintento acotado en un método externo a la transacción (una violación de unicidad marca la transacción como rollback-only).

**Rationale**: ~60 bits de entropía, compacto, imprevisible y legible; evita exponer volumen (como una secuencia) y es más cómodo que un UUID de 36 caracteres en la URL.

**Alternatives considered**: UUID (correcto pero largo), secuencia + Hashids (corto pero predecible), prefijo `RES-` (decorativo, sin valor funcional).

## 6. Semántica de franja y tipo temporal

**Decision**: `LocalDateTime` normalizado con `truncatedTo(ChronoUnit.MINUTES)` en el límite del servicio; envolvente interno `ReservationSlot`. Igualdad = misma fecha y hora local normalizada. Sin duración, sin solapamientos y sin conversión de zona. La validación `@Future` se aplica al DTO antes de normalizar.

**Rationale**: La spec define la franja con la fecha y hora indicadas y hace competir a reservas con la misma fecha y hora; con un único restaurante y sin zona horaria solicitada, la igualdad de fecha/hora local es la regla literal. `Instant` u `OffsetDateTime` introducirían una zona inventada y podrían separar franjas que el negocio considera iguales. Truncar a minutos evita que segundos accidentales creen franjas distintas.

**Alternatives considered**: `OffsetDateTime` con offset del cliente (cambia la igualdad y obliga a decidir zona), `Instant` (semánticamente incorrecto para entrada sin zona), precisión de segundos (franjas duplicates por accidente), compartir un tipo `Slot` entre módulos (módulo extra para un campo).

## 7. Máquina de estados e invariantes

**Decision**: `PENDING → CONFIRMED | REJECTED`, ambos terminales. El servicio decide el resultado; la entidad `Reservation` expone `confirm(tableId)` y `reject()` sin setters públicos, con guardas de coherencia (solo desde `PENDING`; `confirm` exige mesa; `reject` exige sin mesa). `PENDING` es el estado de creación (FR-004) pero se transforma antes del commit: nunca se devuelve ni queda como estado final (FR-014, FR-015). Los mensajes de las guardas son en español.

**Rationale**: Cumple simultáneamente la separación de capas (la decisión de negocio vive en el servicio) y la integridad del dominio (la entidad protege sus invariantes). Estas guardas no son validación de entrada: `@NotBlank`, `@Email`, `@Future` y `@Min(1)` permanecen exclusivamente en el request DTO, como exige la constitución.

**Alternatives considered**: entidad anémica con setters desde el servicio (invariantes dispersos), entidad con lógica de disponibilidad (importaría tipos de `tables` y rompería fronteras), anotaciones de validación en la entidad (prohibidas).

## 8. Fronteras de módulo

**Decision**: `tables` expone únicamente `publicapi.TableAvailabilityPort` con `Optional<AvailableTable> findAndHoldAvailableTable(LocalDateTime slot, int partySize)` y el registro público `AvailableTable(Long tableId, int capacity, String label)`. `RestaurantTable`, `TableOccupancy`, sus repositorios y mappers quedan internos a `tables`. `reservations` expone su funcionalidad como API HTTP (`/api/v1/reservations`) y no necesita un puerto Java adicional hasta que otro módulo la consuma. El `RestControllerAdvice` global vive en la capa REST de `reservations`, dado que hoy es el único módulo con endpoints; se extraería a un paquete técnico compartido solo cuando aparezca un segundo módulo HTTP.

**Decisión sobre `notifications`**: no crear el módulo en esta feature. La spec excluye explícitamente el envío de notificaciones; un puerto vacío sería código especulativo y no verificable. Se registra la desviación en `plan.md` con justificación y propuesta de enmienda MINOR al principio III (crear `notifications` solo cuando exista un requisito que lo justifique, aplicando entonces la misma regla de interfaz pública). Plan de migración: ninguno, porque no existe código previo.

**Rationale**: El puerto de `tables` mantiene la lógica de disponibilidad y el bloqueo dentro de su módulo; pasar tipos JDK (`LocalDateTime`, `Long`, `int`) evita acoplar dominios. Omitir `notifications` respeta el alcance y la regla constitucional de documentar toda desviación.

**Alternatives considered**: puerto `NotificationPort` vacío (YAGNI), tipo `Slot` compartido entre módulos (acoplamiento innecesario), `shared` como módulo de dominio adicional (no previsto por la constitución), exponer entidades JPA de `tables` (prohibido).

## 9. Contrato HTTP, DTOs y errores

**Decision**: `POST /api/v1/reservations` y `GET /api/v1/reservations/{reservationCode}` devuelven `201 Created` ambos resultados de creación (CONFIRMED y REJECTED) con `Location` al recurso; el rechazo por disponibilidad es un resultado de negocio, no un error HTTP. Errores de validación → `400` + `ProblemDetail` con propiedad `errors` (campo/mensaje en español); código desconocido → `404` + `ProblemDetail`. `application/problem+json`, type URIs estables, sin stack traces ni valores rechazados. DTOs de request con `@Valid` y bean validation; response con `reservationCode`, `status`, `reservationTime`, `partySize` y `assignedTableId` anulable (sin exponer nombre ni email). MapStruct para DTO ↔ command y entidad ↔ response. `PENDING` nunca aparece en una respuesta. Detalles en [contracts/reservations-api.md](./contracts/reservations-api.md).

**Rationale**: El rechazo crea y persiste una reserva consultable (FR-007/FR-012), por lo que `201` es semánticamente correcto; `4xx/5xx` induciría reintentos y rompería SC-006. La validación ocurre antes del servicio (nada se persiste). Los DTOs desacoplan el contrato del modelo JPA y evitan exponer datos personales.

**Alternatives considered**: `200` para rechazo (consistente pero menos preciso), `202 Accepted` (la decisión es inmediata, no diferida), `409`/`422` para rechazo (no hay conflicto de estado del cliente), respuesta con mesa anidada (más datos, mayor acoplamiento entre módulos; se prefiere el `assignedTableId`), eco de email/nombre (innecesario y con PII).

## 10. Estrategia de pruebas

**Decision**: Cuatro niveles: (1) `ReservationServiceTest` con JUnit 5 + Mockito para decisiones e invariantes; (2) `@WebMvcTest` + MockMvc con el advice importado para formatos JSON, `Location`, 400/404 y que las peticiones inválidas no llamen al servicio; (3) `@DataJpaTest` sobre H2/Flyway para consultas por franja, unicidad de código y restricciones; (4) un `@SpringBootTest` no transaccional con Testcontainers PostgreSQL y `ExecutorService(2)` + `CountDownLatch` para la carrera por la misma mesa (sin `Thread.sleep`). Una clase ArchUnit pequeña (3-4 reglas) para impedir que controladores usen repositorios/entidades y que las anotaciones de validación queden fuera de los DTOs.

**Rationale**: Cada nivel verifica una responsabilidad distinta y las pruebas de concurrencia necesitan semántica real de BD. MockMvc `jsonPath` funciona además como prueba de forma del contrato. ArchUnit hace cumplir reglas de la constitución que las pruebas de comportamiento no detectan.

**Alternatives considered**: `@SpringBootTest` para todo (lento y con fallos poco localizados), `Thread.sleep` en pruebas de concurrencia (frágil), H2 para locking (difiere de PostgreSQL), suite ArchUnit extensa o ninguna (esta última deja las fronteras sin verificar).

## 11. Plataforma, rendimiento y escala

**Decision**: Servidor JVM, único artefacto ejecutable (Spring Boot), desplegable en Linux/container con JDK 25. No se definen objetivos numéricos de latencia, throughput, concurrencia ni volumen porque la spec los excluye; la verificación se apoya en SC-001…SC-006 (corrección funcional y conteos) y en la prueba determinista de doble asignación. Alcance: un restaurante, mesas preexistentes (capacidades 2/4/8 como datos semilla), una franja por fecha+hora exacta, una mesa por reserva.

**Rationale**: Inventar SLOs sería añadir requisitos no acordados; la constitución y la spec fijan límites suficientes para diseñar. La arquitectura monopuerto y transaccional es adecuada para el volumen desconocido sin introducir colas ni servicios distribuidos.

**Alternatives considered**: definir objetivos arbitrarios (p. ej., p95 < 200 ms), diseñar para alta concurrencia con colas/optimistic locking/retries, o añadir multi-restaurante/zonas horarias: todos fuera del alcance acordado.

## Resolución de recomendaciones divergentes

Las investigaciones propusieron variantes incompatibles; se fijan así para mantener un diseño coherente:

- `OffsetDateTime` vs `LocalDateTime`: gana `LocalDateTime` por la semántica literal de la spec (franja local, sin zona) y porque `@Future` sigue siendo aplicable en el DTO.
- `PENDING` efímero vs persistido dentro de la transacción: la entidad se crea en `PENDING` (FR-004) y se guarda en esa transacción, pero se transiciona antes del commit; externamente solo se observa el estado terminal (FR-015). Así se respetan ambos requisitos.
- Mesa anidada vs `assignedTableId` plano en la respuesta: se elige el identificador plano para no exponer tipos/entidades de `tables` ni duplicar su información en `reservations`.
- `notifications` como puerto vacío vs omisión documentada: omisión con enmienda propuesta, por estar fuera del alcance.
- Esquema solo con Hibernate vs Flyway: Flyway para que el esquema sea reproducible y PostgreSQL no dependa de `ddl-auto`.
