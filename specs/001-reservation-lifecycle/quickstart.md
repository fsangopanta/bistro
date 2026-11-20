# Quickstart: validación del ciclo de vida de una reserva

**Feature**: [spec.md](./spec.md) | **Contrato**: [reservations-api.md](./contracts/reservations-api.md) / [openapi.yaml](./contracts/openapi.yaml) | **Modelo**: [data-model.md](./data-model.md)

Guía ejecutable para verificar la feature de extremo a extremo tras la fase de implementación. No incluye código de implementación: las decisiones están en [research.md](./research.md) y el desglose de trabajo pertenece a `tasks.md`.

## Prerrequisitos

- JDK 25 (LTS).
- Maven wrapper incluido en el repositorio (`./mvnw`); no requiere Maven instalado.
- Docker en ejecución solo para la prueba de concurrencia con Testcontainers (`./mvnw verify`).
- `curl` (y opcionalmente `jq`) para las llamadas HTTP de ejemplo.
- Puerto 8080 libre.

> Las fechas de los ejemplos son futuras respecto a la creación de esta guía (2026-11-20). Si se ejecuta más adelante, sustituir `2026-12-15T19:30:00` por una fecha y hora futuras.

## 1. Arrancar la aplicación

```bash
./mvnw spring-boot:run
```

El perfil por defecto usa H2 en memoria con modo PostgreSQL y carga mesas semilla (capacidades 2, 4 y 8). Esperar el mensaje `Started BistroApplication`. La documentación del contrato está en `contracts/`.

## 2. Ejecutar la batería de pruebas

```bash
./mvnw test     # unitarias, capa web y persistencia H2
./mvnw verify   # añade la prueba de doble asignación con Testcontainers (requiere Docker)
```

Criterios de éxito: todos los tests pasan; la prueba de concurrencia confirma que, para una misma franja y mesa, exactamente una solicitud obtiene `CONFIRMED` y las demás `REJECTED` (SC-004).

## 3. Crear una reserva confirmada

```bash
curl -i -X POST http://localhost:8080/api/v1/reservations \
  -H 'Content-Type: application/json' \
  -d '{"customerName":"Ana García","customerEmail":"ana@example.com","reservationTime":"2026-12-15T19:30:00","partySize":4}'
```

**Esperado**: `201 Created`, cabecera `Location: /api/v1/reservations/{code}`, cuerpo con `status: "CONFIRMED"`, `assignedTableId` no nulo y `reservationCode` de 12 caracteres. Guardar el código como `$CODIGO_CONFIRMADA`.

## 4. Crear una reserva rechazada por capacidad

```bash
curl -i -X POST http://localhost:8080/api/v1/reservations \
  -H 'Content-Type: application/json' \
  -d '{"customerName":"Luis Pérez","customerEmail":"luis@example.com","reservationTime":"2026-12-15T19:30:00","partySize":12}'
```

**Esperado**: `201 Created` (no es un error), `status: "REJECTED"` y `assignedTableId: null`. Guardar el código como `$CODIGO_RECHAZADA`. Ver [SC-006](./spec.md).

## 5. Comprobar que una mesa no se asigna dos veces en la misma franja

Repetir dos veces la misma solicitud para la franja `19:30` con `partySize: 8`:

```bash
curl -s -X POST http://localhost:8080/api/v1/reservations \
  -H 'Content-Type: application/json' \
  -d '{"customerName":"Marta Ruiz","customerEmail":"marta@example.com","reservationTime":"2026-12-15T19:30:00","partySize":8}'
curl -s -X POST http://localhost:8080/api/v1/reservations \
  -H 'Content-Type: application/json' \
  -d '{"customerName":"Pablo Soto","customerEmail":"pablo@example.com","reservationTime":"2026-12-15T19:30:00","partySize":8}'
```

**Esperado**: la primera respuesta es `CONFIRMED` con un `assignedTableId`; la segunda es `REJECTED` sin mesa. Ningún `assignedTableId` se repite entre reservas confirmadas de esa franja (FR-009, SC-004).

## 6. Consultar el estado por código

```bash
curl -i http://localhost:8080/api/v1/reservations/$CODIGO_CONFIRMADA
curl -i http://localhost:8080/api/v1/reservations/$CODIGO_RECHAZADA
curl -i http://localhost:8080/api/v1/reservations/NOEXISTE00001
```

**Esperado**: las dos primeras devuelven `200 OK` con el mismo estado que en la creación (SC-002); la tercera devuelve `404` con `ProblemDetail`, título `Reserva no encontrada` y `Content-Type: application/problem+json` (FR-013).

## 7. Comprobar la validación de entrada

```bash
curl -i -X POST http://localhost:8080/api/v1/reservations \
  -H 'Content-Type: application/json' \
  -d '{"customerName":"","customerEmail":"no-es-email","reservationTime":"2020-01-01T10:00:00","partySize":0}'
```

**Esperado**: `400 Bad Request` con `ProblemDetail` y un array `errors` que identifica `customerName`, `customerEmail`, `reservationTime` y `partySize`, con mensajes en español. No se crea reserva: la respuesta no contiene código y las pruebas del servicio verifican que no hubo persistencia.

## Cobertura de criterios de éxito

| Escenario | Criterio verificado |
|---|---|
| 2 (tests) | SC-001 a SC-006 a nivel automatizado. |
| 3 | SC-001, SC-003, FR-011, FR-016. |
| 4 | SC-006, FR-007, FR-008. |
| 5 | SC-004, FR-009, FR-010. |
| 6 | SC-002, FR-012, FR-013. |
| 7 | FR-002, manejo global de errores y validación en DTO. |

Para la verificación de estados y formatos de error, comparar siempre contra [contracts/reservations-api.md](./contracts/reservations-api.md).
