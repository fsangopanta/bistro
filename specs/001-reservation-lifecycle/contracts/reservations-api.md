# Contrato HTTP: API de reservas

**Feature**: [spec.md](../spec.md) | **Modelo**: [data-model.md](../data-model.md) | **Especificación OpenAPI**: [openapi.yaml](./openapi.yaml)

Interfaz observable del producto (backend sin UI). Base path: `/api/v1`. Codificación:UTF-8. Las solicitudes y respuestas usan `application/json`; los errores usan `application/problem+json` (RFC 7807 / `ProblemDetail` de Spring).

> Los mensajes y títulos dirigidos al cliente están en español. Los identificadores de campos y estados están en inglés.

## Operaciones

| Método | Ruta | Propósito | Éxito | Errores |
|---|---|---|---|---|
| `POST` | `/api/v1/reservations` | Crear una reserva y obtener la decisión inmediata | `201 Created` (`CONFIRMED` o `REJECTED`) | `400` validación, `500` error interno |
| `GET` | `/api/v1/reservations/{reservationCode}` | Consultar el estado por código | `200 OK` | `404` reserva no encontrada, `500` error interno |

`PENDING` nunca aparece en una respuesta: la solicitud termina siempre en `CONFIRMED` o `REJECTED`.

## POST /api/v1/reservations

### Request

```json
{
  "customerName": "Ana García",
  "customerEmail": "ana@example.com",
  "reservationTime": "2026-12-15T19:30:00",
  "partySize": 4
}
```

| Campo | Tipo | Requerido | Validación |
|---|---|---|---|
| `customerName` | string | sí | No vacío (`@NotBlank`). |
| `customerEmail` | string | sí | No vacío y formato de correo válido (`@Email`). |
| `reservationTime` | string (`ISO_LOCAL_DATE_TIME`, sin zona) | sí | No nulo y posterior al momento de la solicitud (`@Future`). El servidor trunca a minutos para definir la franja. |
| `partySize` | integer | sí | No nulo y `>= 1` (`@Min(1)`). |

### Response 201 Created

Cabecera `Location: /api/v1/reservations/{reservationCode}`. El mismo cuerpo se usa para `GET`.

```json
{
  "reservationCode": "7K3M9Q2W8ZP4",
  "status": "CONFIRMED",
  "reservationTime": "2026-12-15T19:30:00",
  "partySize": 4,
  "assignedTableId": 3
}
```

```json
{
  "reservationCode": "B5T1H8N6R4Y2",
  "status": "REJECTED",
  "reservationTime": "2026-12-15T19:30:00",
  "partySize": 12,
  "assignedTableId": null
}
```

| Campo | Tipo | Descripción |
|---|---|---|
| `reservationCode` | string (12 caracteres Base32 Crockford, mayúsculas) | Código público y único; seguro para URL. |
| `status` | enum string: `CONFIRMED` \| `REJECTED` | Resultado terminal. `REJECTED` es un resultado de negocio exitoso, no un error HTTP. |
| `reservationTime` | string (`ISO_LOCAL_DATE_TIME`) | Franja normalizada al minuto. |
| `partySize` | integer | Cantidad de comensales solicitada. |
| `assignedTableId` | integer \| null | Identificador de la mesa asignada; `null` cuando `status = REJECTED`. |

El rechazo por falta de disponibilidad devuelve `201` con `status: "REJECTED"` y `assignedTableId: null`; la reserva existe y puede consultarse por código.

### Response 400 Bad Request (validación)

No se crea ninguna reserva; `Content-Type: application/problem+json`.

```json
{
  "type": "https://api.bistro.es/problems/validacion",
  "title": "Solicitud inválida",
  "status": 400,
  "detail": "Corrija los campos indicados antes de reintentar.",
  "instance": "/api/v1/reservations",
  "errors": [
    { "field": "customerEmail", "message": "El correo electrónico debe tener un formato válido." },
    { "field": "partySize", "message": "La cantidad de comensales debe ser al menos 1." }
  ]
}
```

`errors` incluye todos los campos inválidos; `field` corresponde al nombre de la propiedad del request DTO y `message` está en español. No se devuelven valores rechazados, trazas, nombres de clase ni detalles internos.

## GET /api/v1/reservations/{reservationCode}

### Response 200 OK

Mismo cuerpo que la creación; ver ejemplos anteriores. El estado devuelto es el estado final asignado al crear la reserva.

### Response 404 Not Found

```json
{
  "type": "https://api.bistro.es/problems/no-encontrado",
  "title": "Reserva no encontrada",
  "status": 404,
  "detail": "No existe una reserva con el código '7K3M9Q2W8ZP4'.",
  "instance": "/api/v1/reservations/7K3M9Q2W8ZP4"
}
```

## Error interno (500)

Respuesta neutral, sin filtrar detalles: `type: https://api.bistro.es/problems/error-interno`, `title: "Error interno"`, `detail: "Se produjo un error inesperado. Inténtelo de nuevo más tarde."`.

## Reglas de contrato derivadas de los requisitos

| Requisito | Garantía en el contrato |
|---|---|
| FR-003 / FR-011 | `reservationCode` único y presente en la creación. |
| FR-008 / SC-006 | Rechazo por disponibilidad con HTTP `201` y `status: REJECTED`. |
| FR-010 / SC-003 | `assignedTableId` no nulo solo cuando `status = CONFIRMED`. |
| FR-012 / SC-002 | `GET` devuelve exactamente el estado asignado al crear. |
| FR-013 | Código inexistente → `404` con `ProblemDetail`. |
| FR-014 / FR-015 / SC-005 | `status` solo `CONFIRMED`/`REJECTED` en respuestas; nunca `PENDING`. |
| FR-016 | Rutas y versionado `/api/v1/`. |
