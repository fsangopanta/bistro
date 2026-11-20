# Bistro

Backend del ciclo de vida de reservas de un restaurante. API HTTP construida con **Java 25** y
**Spring Boot 4.2** (`spring-boot-starter-webmvc`), persistencia JPA, Flyway, H2 en modo PostgreSQL
para desarrollo/pruebas y PostgreSQL para integración.

## Prerrequisitos

- JDK 25.
- Maven Wrapper incluido (`./mvnw`); no hace falta Maven instalado.
- Docker solo para la prueba de concurrencia con Testcontainers (`./mvnw verify`).
- Puerto 8080 libre.

## Arranque

```bash
./mvnw spring-boot:run
```

El perfil por defecto usa H2 en memoria (`MODE=PostgreSQL`), ejecuta las migraciones de Flyway y
carga tres mesas semilla (capacidades 2, 4 y 8). La aplicación queda disponible en
`http://localhost:8080`.

## Pruebas

```bash
./mvnw test     # unitarias, capa web y persistencia H2
./mvnw verify   # añade la prueba de doble asignación con Testcontainers (requiere Docker)
```

La prueba de concurrencia se desactiva automáticamente si Docker no está disponible; con Docker
en ejecución verifica que solo una de dos solicitudes simultáneas obtiene la mesa.

## API

| Método | Ruta | Descripción |
|---|---|---|
| `POST` | `/api/v1/reservations` | Crea una reserva y devuelve la decisión inmediata (`CONFIRMED` o `REJECTED`). |
| `GET` | `/api/v1/reservations/{reservationCode}` | Consulta el estado por código. |

### Crear una reserva

```bash
curl -i -X POST http://localhost:8080/api/v1/reservations \
  -H 'Content-Type: application/json' \
  -d '{"customerName":"Ana García","customerEmail":"ana@example.com","reservationTime":"2026-12-15T19:30:00","partySize":4}'
```

Respuesta `201 Created` con cabecera `Location`:

```json
{
  "reservationCode": "7K3M9Q2W8ZP4",
  "status": "CONFIRMED",
  "reservationTime": "2026-12-15T19:30:00",
  "partySize": 4,
  "assignedTableId": 3
}
```

El rechazo por falta de disponibilidad es un resultado de negocio y también devuelve `201`, con
`status: "REJECTED"` y `assignedTableId: null`.

### Consultar una reserva

```bash
curl -i http://localhost:8080/api/v1/reservations/7K3M9Q2W8ZP4
```

Los errores usan `application/problem+json` (`ProblemDetail`, RFC 7807): `400` para validación y
`404` para códigos inexistentes. Los mensajes al cliente están en español.

El contrato completo y los escenarios de verificación están en
[`specs/001-reservation-lifecycle/contracts/reservations-api.md`](specs/001-reservation-lifecycle/contracts/reservations-api.md)
y [`specs/001-reservation-lifecycle/quickstart.md`](specs/001-reservation-lifecycle/quickstart.md).

## Convenciones

- Identificadores en inglés; mensajes, logs y excepciones en español.
- Endpoints versionados bajo `/api/v1/`.
- DTOs para peticiones y respuestas; las entidades JPA no salen de su módulo.
- Mapeo con MapStruct.
- Commits con el formato `clase-NN-slug`, por ejemplo `feature-01-reservar-mesa`.
