<!--
SYNC IMPACT REPORT
Version change: (sin versión previa — plantilla sin resolver) → 1.0.0
Modified principles: N/A (primera adopción)
Added sections:
  - I. Calidad del código y separación por capas
  - II. Manejo de errores y validación de entrada
  - III. Arquitectura modular monolítica
  - IV. Convenciones de código e interfaces
  - V. Convenciones de repositorio
  - Stack tecnológico y dependencias
  - Flujo de desarrollo y revisión
Removed sections: N/A
Follow-up TODOs:
  - RATIFICATION_DATE: se fija 2026-11-18 al ser la primera adopción; confirmar si
    la fecha de ratificación original debe ser distinta.
-->
# Bistro Constitution

## Core Principles

### I. Calidad del código y separación por capas
El código MUST aplicar los principios SOLID y las prácticas de clean code. Cada
funcionalidad MUST separar sus responsabilidades en las capas `controller`,
`service` y `repository`: los controladores gestionan únicamente HTTP, los
servicios contienen la lógica de negocio y los repositorios encapsulan el
acceso a datos. Ninguna clase MUST asumir responsabilidades de otra capa.
**Rationale:** La separación evita el acoplamiento entre transporte, negocio y
persistencia, y permite que cada capa sea sustituible y testeable de forma
aislada.

### II. Manejo de errores y validación de entrada
Todos los errores de la API MUST gestionarse de forma global mediante
`@RestControllerAdvice` y MUST devolverse como `ProblemDetail` conforme a
RFC 7807, con mensajes al cliente en español. La entrada MUST validarse con
Bean Validation en los DTOs de request; las entidades y los controladores
MUST NOT contener reglas de validación de entrada.
**Rationale:** Un único punto de manejo garantiza respuestas consistentes y
evita filtrar detalles internos; validar en el DTO mantiene el dominio limpio.

### III. Arquitectura modular monolítica
El sistema MUST desplegarse como un único artefacto (monolito modular). Los
módulos MUST organizarse como sub-paquetes: `reservations`, `tables` y
`notifications`. Cada módulo MUST tener su propio dominio, su repositorio y
sus interfaces públicas. El acceso entre módulos MUST realizarse únicamente a
través de esas interfaces públicas; un módulo MUST NOT importar tipos internos
de otro módulo.
**Rationale:** Las fronteras explícitas permiten evolucionar cada dominio de
forma independiente sin asumir el coste operativo de un sistema distribuido.

### IV. Convenciones de código e interfaces
Los identificadores, clases y métodos MUST estar en inglés. Los comentarios,
logs, mensajes de excepción y textos dirigidos al cliente MUST estar en
español. Los endpoints MUST versionarse bajo `/api/v1/`. Las peticiones y
respuestas MUST usar DTOs; las entidades JPA MUST NOT exponerse nunca fuera de
su módulo. El mapeo entre entidades y DTOs MUST realizarse con MapStruct.
**Rationale:** Separar el idioma del código y el de la comunicación evita
ambigüedad; los DTOs desacoplan el contrato HTTP del modelo de persistencia y
MapStruct elimina el mapeo manual repetitivo.

### V. Convenciones de repositorio
Cada commit MUST seguir el formato `clase-NN-slug`, por ejemplo
`feature-01-reservar-mesa`. El repositorio MUST incluir un `README.md` con
instrucciones para arrancar el proyecto.
**Rationale:** Un formato uniforme hace legible el historial y el README
reduce la fricción para incorporar personas al proyecto.

## Stack tecnológico y dependencias
El stack se deriva de los principios: Java y ecosistema Spring (MVC y Data
JPA), Bean Validation para DTOs y MapStruct para el mapeo entidad/DTO. Cada
módulo MUST declarar las dependencias que necesita para cumplir estos
principios.

## Flujo de desarrollo y revisión
Toda revisión de código MUST verificar la separación por capas, el uso de
`ProblemDetail`, la validación en DTOs, las fronteras de módulo, el idioma de
identificadores y mensajes, el versionado `/api/v1/` y el formato de commit.
Los cambios que incumplan un principio MUST incluir una justificación
explícita y una propuesta de enmienda de esta constitución.

## Governance
Esta constitución prevalece sobre cualquier otra práctica del repositorio.
Las enmiendas MUST proponerse con documentación del cambio, aprobación del
equipo y un plan de migración del código afectado. Las versiones siguen SemVer:
MAJOR para eliminar o redefinir principios, MINOR para añadir principios o
secciones, PATCH para aclaraciones y correcciones. Toda revisión MUST comprobar
el cumplimiento; cualquier complejidad adicional MUST estar justificada.

**Version**: 1.0.0 | **Ratified**: 2026-11-18 | **Last Amended**: 2026-11-18
