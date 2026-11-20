# Feature Specification: Ciclo de vida de una reserva en bistro

**Feature Branch**: `001-reservation-lifecycle`

**Created**: 2026-11-18

**Status**: Draft

**Input**: User description: "Feature: ciclo de vida de una reserva en bistro. Un cliente solicita una mesa para una franja horaria; el sistema verifica si hay una mesa disponible con capacidad suficiente y, en el mismo flujo, la asigna y confirma o la rechaza. El resultado es inmediato y terminal. El cliente puede consultar el estado usando el código de reserva."

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Solicitar una reserva y obtener un código (Priority: P1)

Un cliente envía sus datos (nombre, email, fecha y hora de la reserva y cantidad de
comensales) para pedir una mesa. El sistema registra la solicitud, le asigna un código
que lo identifica públicamente y le devuelve el estado resultante de la evaluación.

**Why this priority**: Es la puerta de entrada a toda la feature; sin ella no existe la
reserva ni el código que permite consultarla después.

**Independent Test**: Enviar una solicitud con datos válidos y comprobar que la respuesta
contiene un código de reserva único y un estado final (CONFIRMED o REJECTED).

**Acceptance Scenarios**:

1. **Given** un cliente con nombre y email válidos, **When** envía una solicitud con
   fecha y hora futuras y una cantidad de comensales válida, **Then** el sistema crea la
   reserva, genera un código único y devuelve un estado CONFIRMED o REJECTED.
2. **Given** una solicitud con datos ausentes o con formato inválido, **When** se envía,
   **Then** el sistema no crea la reserva e informa qué datos deben corregirse.
3. **Given** dos solicitudes distintas, **When** ambas se registran, **Then** cada una
   recibe un código de reserva diferente.

---

### User Story 2 - Confirmar o rechazar según disponibilidad (Priority: P1)

El sistema evalúa la disponibilidad de mesas para la franja solicitada. Si hay una mesa
libre con capacidad suficiente, se la asigna y la reserva queda confirmada; si no hay,
la reserva queda rechazada. Ambas salidas son resultados normales del negocio.

**Why this priority**: Es la decisión central de la feature; define si el cliente obtiene
mesa y garantiza que no se asigne una mesa ya ocupada.

**Independent Test**: Preparar una franja con una mesa libre suficiente y otra sin mesas
libres suficientes, enviar una solicitud en cada caso y comprobar los estados CONFIRMED y
REJECTED respectivamente, incluida la mesa asignada en el primer caso.

**Acceptance Scenarios**:

1. **Given** una mesa libre con capacidad mayor o igual a la cantidad de comensales en la
   franja solicitada, **When** se evalúa la solicitud, **Then** se asigna esa mesa y la
   reserva queda en estado CONFIRMED.
2. **Given** ninguna mesa libre con capacidad suficiente en la franja solicitada,
   **When** se evalúa la solicitud, **Then** la reserva queda en estado REJECTED sin mesa
   asignada y la respuesta se entrega como un resultado exitoso, no como error del sistema.
3. **Given** una mesa ya asignada a una reserva en una franja, **When** otra solicitud
   evalúa esa misma franja, **Then** esa mesa no se asigna a la segunda reserva.
4. **Given** una reserva, **When** se evalúa y no se le ha asignado ninguna mesa,
   **Then** su estado no puede ser CONFIRMED.

---

### User Story 3 - Consultar el estado de una reserva (Priority: P2)

El cliente utiliza el código recibido al crear la solicitud para consultar en qué estado
se encuentra su reserva.

**Why this priority**: Cierra el ciclo de vida al permitir verificar el resultado sin
necesitar otro dato que no sea el código. Depende de la historia 1, pero es testeable de
forma aislada una vez existe una reserva de prueba.

**Independent Test**: Crear una reserva, consultar por su código y comprobar que el estado
devuelto coincide con el estado asignado al crearla.

**Acceptance Scenarios**:

1. **Given** una reserva creada con un código, **When** el cliente consulta ese código,
   **Then** obtiene el estado actual de la reserva.
2. **Given** un código que no corresponde a ninguna reserva, **When** se consulta,
   **Then** el sistema informa que no se encontró la reserva.

---

### Edge Cases

- Cantidad de comensales mayor que la capacidad de todas las mesas disponibles: la
  reserva queda REJECTED sin asignar mesa.
- Franja horaria sin mesas disponibles: la reserva queda REJECTED como resultado de
  negocio, no como fallo del sistema.
- Varias mesas libres con capacidad suficiente: se asigna una sola mesa por reserva y no
  se reutiliza para otra reserva en la misma franja.
- Solicitudes para la misma franja que compiten por una mesa: solo una puede obtenerla;
  la otra se resuelve con otra mesa libre o con REJECTED.
- Fecha y hora pasadas, email mal formado, nombre vacío o cantidad de comensales menor que
  uno: la solicitud no crea una reserva.
- Código de consulta inexistente: el sistema informa que no se encontró la reserva.
- Estado PENDING: nunca es el estado final devuelto al cliente; la solicitud termina en
  CONFIRMED o REJECTED.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: El sistema MUST aceptar solicitudes de reserva con nombre del cliente,
  email, fecha y hora de la reserva y cantidad de comensales.
- **FR-002**: El sistema MUST validar que el nombre y el email estén presentes, que el
  email tenga un formato válido, que la fecha y hora sean futuras y que la cantidad de
  comensales sea al menos uno.
- **FR-003**: El sistema MUST generar un código de reserva único que identifique
  públicamente cada reserva.
- **FR-004**: El sistema MUST crear cada reserva en estado PENDING como estado inicial.
- **FR-005**: El sistema MUST evaluar la disponibilidad de mesas cuya capacidad sea mayor
  o igual que la cantidad de comensales para la franja solicitada.
- **FR-006**: Si existe al menos una mesa libre con capacidad suficiente, el sistema MUST
  asignar una de ellas y MUST fijar el estado de la reserva en CONFIRMED.
- **FR-007**: Si no existe ninguna mesa libre con capacidad suficiente, el sistema MUST
  fijar el estado de la reserva en REJECTED y MUST NOT asignarle mesa.
- **FR-008**: El rechazo por falta de disponibilidad MUST comunicarse como un resultado de
  negocio exitoso, no como un error del sistema.
- **FR-009**: Una mesa asignada a una reserva en una franja MUST NOT asignarse a otra
  reserva en la misma franja.
- **FR-010**: El sistema MUST NOT fijar una reserva en CONFIRMED sin una mesa asignada.
- **FR-011**: La respuesta de creación MUST incluir el código de reserva y el estado
  resultante.
- **FR-012**: El sistema MUST permitir consultar el estado de una reserva usando su código
  y MUST devolver el estado actual.
- **FR-013**: Si no existe una reserva con el código consultado, el sistema MUST informar
  que no se encontró la reserva.
- **FR-014**: Los únicos estados de una reserva MUST ser PENDING, CONFIRMED y REJECTED;
  el sistema MUST NOT introducir otros estados.
- **FR-015**: Al completarse la solicitud, la reserva MUST terminar en CONFIRMED o
  REJECTED y MUST NOT permanecer en PENDING.
- **FR-016**: La creación de solicitudes MUST exponerse en `POST /api/v1/reservations` y
  la consulta por código en `GET /api/v1/reservations/{reservationCode}`.

### Key Entities *(include if feature involves data)*

- **Reservation**: Solicitud de mesa de un cliente. Atributos: `reservationCode`
  (identificador público y único), `customerName`, `customerEmail`, `reservationTime`
  (fecha y hora de la reserva, que define la franja), `partySize` (cantidad de
  comensales), `status` (PENDING, CONFIRMED o REJECTED) y `assignedTableId` (mesa
  asignada, presente solo si la reserva está CONFIRMED).
- **Table**: Mesa del restaurante con un identificador y una capacidad. Se consulta para
  evaluar disponibilidad y asignación; su creación y edición quedan fuera de esta feature.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: El 100 % de las solicitudes con datos válidos recibe un código de reserva
  único y un estado final CONFIRMED o REJECTED en la respuesta de creación.
- **SC-002**: El 100 % de las reservas creadas puede consultarse por su código y devuelve
  exactamente el estado que se le asignó al crearla.
- **SC-003**: El 100 % de las reservas CONFIRMED tiene una mesa asignada y el 100 % de las
  reservas REJECTED no la tiene.
- **SC-004**: Cero mesas aparecen asignadas a más de una reserva CONFIRMED en la misma
  franja horaria.
- **SC-005**: Cero reservas permanecen en estado PENDING una vez completada la solicitud.
- **SC-006**: El 100 % de los rechazos por falta de disponibilidad se entrega como
  resultado exitoso con estado REJECTED, sin comunicarse como error del sistema.

## Assumptions

- bistro atiende a un único restaurante; no existen múltiples locales ni selección de
  sede.
- No hay autenticación ni cuentas de usuario: el cliente se identifica solo por nombre y
  email en la solicitud.
- Al ser un backend sin interfaz gráfica, los endpoints HTTP indicados son la interfaz
  observable del producto: se documentan como contrato externo, no como detalle interno de
  implementación.
- La fecha y hora indicadas en la solicitud definen una franja horaria; dos reservas con
  la misma fecha y hora compiten por las mesas de esa franja.
- Cada reserva asigna como máximo una mesa; si varias cumplen los requisitos, se elige una
  de ellas sin duplicar la asignación.
- La validación mínima de la solicitud es: nombre y email obligatorios, email con formato
  válido, fecha y hora futuras y cantidad de comensales mayor o igual que uno.
- PENDING es un estado inicial transitorio: la respuesta de creación ya contiene el estado
  terminal porque la decisión es inmediata.
- Las mesas y su capacidad se consideran datos disponibles para la evaluación; la gestión
  de mesas (crear, editar) es otra feature y no forma parte de este alcance.
- Quedan fuera de alcance: pagos, menú, pedidos de comida, cancelación, reprogramación,
  lista de espera y envío de notificaciones.
- No se definen métricas de negocio (satisfacción, tiempos de respuesta, concurrencia ni
  volumen): no aplican en esta etapa según el alcance indicado.
