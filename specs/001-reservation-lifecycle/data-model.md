# Data Model: Ciclo de vida de una reserva en bistro

**Feature**: [spec.md](./spec.md) | **Decisiones técnicas**: [research.md](./research.md)

## Visión general

Un restaurante, mesas preexistentes y reservas efímeras en su decisión. Cada reserva se crea en `PENDING` y termina en `CONFIRMED` (con una mesa asignada) o `REJECTED` (sin mesa) dentro de la misma transacción. La disponibilidad de mesas por franja es propiedad del módulo `tables`; la reserva guarda solo el identificador público de la mesa asignada, sin navegar a la entidad de otro módulo.

## Entidades

### Reservation (módulo `reservations`)

Entidad JPA interna del módulo; nunca se expone fuera de él.

| Campo | Tipo | Restricciones | Descripción |
|---|---|---|---|
| `id` | `Long` | PK, generado | Identificador técnico interno. |
| `code` | `String` | `VARCHAR(12)`, `UNIQUE`, `NOT NULL` | Código público en Base32 Crockford; identifica la reserva en la API. |
| `customerName` | `String` | `NOT NULL` | Nombre del cliente (solo entrada; no se devuelve). |
| `customerEmail` | `String` | `NOT NULL`, formato válido validado en el DTO | Email del cliente (solo entrada; no se devuelve). |
| `reservationTime` | `LocalDateTime` | `NOT NULL`, futuro en el momento de la solicitud, normalizado al minuto | Franja solicitada; identifica la franja junto con la mesa. |
| `partySize` | `int` | `>= 1` | Cantidad de comensales. |
| `status` | `ReservationStatus` | `NOT NULL`, solo `PENDING`, `CONFIRMED`, `REJECTED` | Estado de la reserva. |
| `assignedTableId` | `Long` | nullable, FK a `restaurant_tables.id`, `UNIQUE (assignedTableId, reservationTime)` | Mesa asignada; presente solo si `status = CONFIRMED`. |

**Invariantes de la entidad**: sin setters públicos de estado; `confirm(tableId)` exige `PENDING` y un `tableId` no nulo; `reject()` exige `PENDING` y ninguna mesa asignada. Los mensajes de incumplimiento son en español. La validación de entrada no vive aquí (constitución, principio II).

### RestaurantTable (módulo `tables`)

| Campo | Tipo | Restricciones | Descripción |
|---|---|---|---|
| `id` | `Long` | PK, generado | Identificador de la mesa. |
| `label` | `String` | `VARCHAR`, `UNIQUE`, `NOT NULL` | Etiqueta legible (p. ej., `Mesa 1`). |
| `capacity` | `int` | `NOT NULL`, `> 0` | Capacidad máxima de comensales. |

Su creación y edición quedan fuera de esta feature; el esquema incluye datos semilla (2/4/8 lugares) cargados solo en perfiles embebidos o por migración de datos del entorno.

### TableOccupancy (módulo `tables`)

| Campo | Tipo | Restricciones | Descripción |
|---|---|---|---|
| `id` | `Long` | PK, generado | Identificador técnico. |
| `tableId` | `Long` | `NOT NULL`, FK a `restaurant_tables.id` | Mesa ocupada. |
| `slot` | `LocalDateTime` | `NOT NULL`, normalizado al minuto | Franja ocupada. |
| `reservationCode` | `String` | `NOT NULL` | Código de la reserva que ocupa la mesa (valor publicado por el módulo `reservations`, sin importar su entidad). |
| — | — | `UNIQUE (tableId, slot)` | Garantiza que una mesa no se asigne dos veces en la misma franja. |

Es la fuente autoritativa de disponibilidad. Se escribe en la misma transacción que la reserva; si falla cualquier paso, ambas escrituras se revierten.

## Relaciones

```text
Reservation.assignedTableId  ──(FK lógica, solo ID)──>  RestaurantTable.id
TableOccupancy.tableId       ──(FK)──>                  RestaurantTable.id
TableOccupancy.reservationCode ──(valor textual)──>     Reservation.code
```

No hay asociaciones JPA entre entidades de módulos distintos: el módulo `tables` publica `AvailableTable(Long tableId, int capacity, String label)` como tipo de lectura y `reservations` conserva únicamente el `Long`.

## Máquina de estados

```text
              creación (FR-004)
                    │
                    ▼
                 PENDING
              ┌─────┴─────┐
   mesa libre │           │ sin mesa libre
              ▼           ▼
         CONFIRMED     REJECTED
         (terminal)   (terminal)
```

| Transición | Condición | Efecto |
|---|---|---|
| `PENDING → CONFIRMED` | Existe mesa con `capacity >= partySize` y libre en la franja | Asigna `assignedTableId`, crea el `TableOccupancy` y fija `CONFIRMED`. |
| `PENDING → REJECTED` | No existe mesa libre con capacidad suficiente | `assignedTableId` permanece `null`, sin occupancy, estado `REJECTED`. |

`PENDING` se crea dentro de la transacción y se transforma antes del commit: nunca se devuelve al cliente ni persiste como estado final (FR-014, FR-015). `CONFIRMED` y `REJECTED` son terminales: cualquier nueva transición desde ellos se rechaza.

## Reglas de validación

**Entrada (solo DTO de request, Bean Validation)**: `customerName` `@NotBlank`; `customerEmail` `@NotBlank` + `@Email`; `reservationTime` `@NotNull` + `@Future`; `partySize` `@NotNull` + `@Min(1)`. Una solicitud inválida no crea ninguna reserva y responde `400` con detalle por campo en español.

**Dominio/persistencia**:

- `code` único (reintento acotado ante colisión).
- `CONFIRMED` ⇔ `assignedTableId` no nulo; `REJECTED` ⇔ `assignedTableId` nulo (restricción `CHECK`).
- Una mesa puede tener como máximo una reserva confirmada por franja: `UNIQUE (assignedTableId, reservationTime)` en `reservations` y `UNIQUE (tableId, slot)` en `table_occupancies`, además del bloqueo pesimista que serialize la selección.
- Capacidad de la mesa asignada `>= partySize`.
- Máximo una mesa por reserva.
- `status` restringido a los tres valores permitidos.

## Esquema físico y mapeo

El esquema se versiona con Flyway (`src/main/resources/db/migration`): tablas `reservations`, `restaurant_tables` y `table_occupancies`, con índice en `(reservation_time, assigned_table_id)` y las restricciones anteriores. Hibernate usa `ddl-auto=validate`. El esquema y la estrategia de datos semilla se detallan en [research.md](./research.md#3-persistencia-y-esquema).

MapStruct genera el mapeo de `CreateReservationRequest` → `CreateReservationCommand` y de la entidad `Reservation` → `ReservationResponse` (incluida la conversión del enum a cadena). Las entidades no se exponen en ningún DTO ni paquete público de otro módulo.
