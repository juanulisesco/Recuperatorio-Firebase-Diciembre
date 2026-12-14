# Implementation Plan: ABM de Turnos Disponibles (Horarios Excepcionales)

**Branch**: `003-abm-turnos-disponibles` | **Date**: 2026-12-14 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `/specs/003-abm-turnos-disponibles/spec.md`

## Summary

El administrador puede crear, consultar, modificar y dar de baja horarios excepcionales (de 1 hora,
inicio en cualquier minuto) fuera de la jornada habitual de un peluquero, que se ofrecen a los
clientes como cualquier otro horario. Enfoque: nueva entidad `HorarioExcepcional` con baja lógica;
el estado libre/reservado se deriva del `Turno` asociado; disponibilidad unificada en un único
servicio; solapamientos garantizados en BD con una restricción de exclusión de PostgreSQL y
concurrencia con bloqueo pesimista de la fila del horario. Ver [research.md](research.md).

**Dependencia**: se apoya en el modelo y la autenticación de `001-reserva-turnos`, que aún no
tienen plan ni código en el repositorio; esta funcionalidad se implementa después de la base de
`001` (usuarios, turnos, login, disponibilidad habitual).

## Technical Context

**Language/Version**: Java 21 (backend), TypeScript con React 18 (frontend)

**Primary Dependencies**: Spring Boot 3.x (Web, Data JPA, Security, Validation), Flyway (migraciones),
React, Vite

**Storage**: PostgreSQL 16 con extensión `btree_gist`

**Testing**: JUnit 5, Mockito, PostgreSQL embebido de zonky; Vitest y React Testing Library

**Target Platform**: servidor Linux (backend en contenedor) y navegador de escritorio/celular
(frontend); despliegue definido en `002-despliegue-policloud`

**Project Type**: web-service + SPA (backend y frontend separados)

**Performance Goals**: respuesta fluida en uso normal; alta visible para clientes en menos de 1
minuto (SC-002), sin metas numéricas de throughput

**Constraints**: hora local única del negocio (`America/Argentina/Buenos_Aires`); duración fija de 1
hora; cero solapamientos por peluquero (SC-004); solo rol `ADMIN` (FR-010)

**Scale/Scope**: negocio pequeño (2 peluqueros iniciales, decenas de turnos por día); 1 pantalla de
administración y 5 endpoints nuevos

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Principio | Evaluación | Estado |
|-----------|------------|--------|
| I. Idioma y nomenclatura en español | Entidades, tablas, endpoints, mensajes y documentación en español | Cumple |
| II. Convención de nomenclatura | `HorarioExcepcional`, `HorarioExcepcionalService`, tabla `horarios_excepcionales`, columnas `fecha_hora_inicio`, `/api/horarios-excepcionales`, componentes PascalCase, hook `useHorariosExcepcionales` | Cumple |
| III. Capas y SOLID | Controller → Service → Repository → Entity con DTO; el Controller no accede al Repository; sin exponer entidades JPA | Cumple |
| IV. DRY | Disponibilidad y solapamiento en `DisponibilidadService`/`HorarioExcepcionalService`, no replicados en el frontend ni en controladores | Cumple |
| V. Pruebas (NON-NEGOTIABLE) | Unitarias, integración con PostgreSQL real, seguridad por rol y Vitest; reglas críticas con prueba que falla sin implementación | Cumple |
| VI. Estructura y decisiones documentadas | Estructura según la sección de arquitectura; decisiones en [research.md](research.md) | Cumple |
| VII. Gobernanza del modelo de datos | Migración `V3__...sql` + actualización de `docs/modelo-datos.md` ([data-model.md](data-model.md)) | Cumple con enmienda (ver Complexity Tracking) |
| Pila tecnológica | Flyway no figura en la pila | Requiere enmienda |
| Modelo de permisos (deny-by-default) | Solo `ADMIN`; el resto denegado | Cumple |

**Re-evaluación post-diseño**: sin cambios; los artefactos de Fase 1 mantienen el cumplimiento. La
única desviación (Flyway) está justificada abajo.

## Project Structure

### Documentation (this feature)

```text
specs/003-abm-turnos-disponibles/
├── plan.md              # Este archivo
├── research.md          # Fase 0
├── data-model.md        # Fase 1
├── quickstart.md        # Fase 1
├── contracts/
│   └── horarios-excepcionales.openapi.yaml
└── tasks.md             # Fase 2 (/speckit-tasks; no creado por /speckit-plan)
```

### Source Code (repository root)

```text
backend/
├── src/main/java/ar/edu/ipm/ulicut/
│   ├── controller/
│   │   └── HorarioExcepcionalController.java        # nuevo
│   ├── service/
│   │   ├── HorarioExcepcionalService.java           # nuevo: ABM y reglas
│   │   └── DisponibilidadService.java               # modifica 001: unifica habitual + excepcional
│   ├── repository/
│   │   └── HorarioExcepcionalRepository.java        # nuevo
│   ├── entity/
│   │   ├── HorarioExcepcional.java                  # nuevo
│   │   └── Turno.java                               # modifica 001: horarioExcepcional (opcional)
│   ├── dto/                                         # solicitud/respuesta de horarios excepcionales
│   ├── config/                                      # reglas de seguridad por rol, Clock
│   └── exception/                                   # excepciones de negocio mapeadas a 400/409
├── src/main/resources/db/migration/
│   └── V3__horarios_excepcionales.sql               # nuevo
└── src/test/java/ar/edu/ipm/ulicut/
    ├── service/                                     # unitarias (Mockito)
    └── integration/                                 # PostgreSQL embebido: ABM, solapamiento, concurrencia, roles

frontend/
├── src/
│   ├── pages/AdminHorariosExcepcionales.tsx         # nuevo
│   ├── components/                                  # FormularioHorarioExcepcional, TablaHorariosExcepcionales
│   ├── hooks/useHorariosExcepcionales.ts            # nuevo
│   ├── services/horariosExcepcionalesService.ts     # nuevo (acceso a la API)
│   └── types/horarioExcepcional.ts                  # nuevo
└── tests/                                           # Vitest + React Testing Library

docs/
└── modelo-datos.md                                  # actualización obligatoria (Principio VII)
```

**Structure Decision**: aplicación web con `backend/` (Spring Boot en capas) y `frontend/` (React SPA),
como describe la arquitectura propuesta de la constitución. Los paquetes y carpetas coinciden con
las estructuras orientativas allí indicadas.

## Complexity Tracking

| Violation | Why Needed | Simpler Alternative Rejected Because |
|-----------|------------|-------------------------------------|
| Incorporar Flyway (no listado en la pila de la constitución) | El Principio VII exige scripts de migración versionados; Flyway aplica y registra su estado | Scripts SQL manuales sin control de versiones aplicadas: sin garantía de orden ni de aplicación. Requiere enmienda de la constitución antes de adoptarse |
| Extensión PostgreSQL `btree_gist` y restricción `EXCLUDE` | Garantiza sin solapamientos incluso con altas simultáneas y minutos arbitrarios | Solo validar en el servicio: vulnerable a condiciones de carrera (SC-004) |
