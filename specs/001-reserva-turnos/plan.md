# Implementation Plan: Reserva de Turnos para Peluquería

**Branch**: `001-reserva-turnos` | **Date**: 2026-12-14 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `/specs/001-reserva-turnos/spec.md`

## Summary

Sistema web para que los clientes de la peluquería se registren, inicien sesión y reserven turnos de
1 hora con un peluquero (lunes a sábado, 10:00–12:00 y 14:00–19:00); los peluqueros ven su agenda;
los clientes ven su historial y cancelan; y el administrador gestiona usuarios y turnos. Enfoque:
backend Spring Boot en capas con API REST sin estado (JWT con lista de revocados para el cierre de
sesión), PostgreSQL como fuente de verdad con índices únicos parciales que garantizan cero
solapamientos, y frontend React (SPA) que solo presenta lo que devuelve la API. Ver
[research.md](research.md).

Esta es la base sobre la que se construye `003-abm-turnos-disponibles` (que añade horarios
excepcionales) y la aplicación que publica `002-despliegue-policloud`.

## Technical Context

**Language/Version**: Java 21 (backend), TypeScript con React 18 (frontend)

**Primary Dependencies**: Spring Boot 3.5.x (Web, Data JPA, Security, Validation, OAuth2 Resource
Server para JWT), springdoc-openapi (Swagger UI, solo fuera de producción), Flyway, BCrypt; React,
React Router, Vite

**Storage**: PostgreSQL 16 (única base de datos); migraciones versionadas con Flyway (`V1`, `V2`)

**Testing**: JUnit 5, Mockito, PostgreSQL embebido de zonky para pruebas de integración (sin Docker);
Vitest y React Testing Library

**Target Platform**: servidor Linux (backend en contenedor) y navegador de escritorio y celular
(frontend); el despliegue lo define `002-despliegue-policloud`

**Project Type**: web-service + SPA (backend y frontend separados)

**Performance Goals**: respuesta fluida en uso normal; registro a primera reserva en menos de 3
minutos (SC-001); sin metas numéricas de throughput

**Constraints**: hora local única del negocio (`America/Argentina/Buenos_Aires`); turnos de 1 hora;
cero solapamientos del peluquero (SC-002); roles `ADMIN`, `PELUQUERO`, `CLIENTE` con acceso
denegado por defecto; secretos y credenciales del administrador solo por variables de entorno;
idioma español

**Scale/Scope**: negocio pequeño (2 peluqueros iniciales, pocas decenas de turnos por día, una
cuenta de administrador); ~20 endpoints y 7 pantallas

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Principio | Evaluación | Estado |
|-----------|------------|--------|
| I. Idioma y nomenclatura en español | Entidades, atributos (`esPeluquero`, `esAdmin`), tablas, endpoints, mensajes y documentación en español | Cumple |
| II. Convención de nomenclatura | `Turno`, `TurnoService`, `TurnoRepository`; tablas `usuarios`, `turnos`; columnas `fecha_hora_inicio`; `/api/turnos`; componentes PascalCase; hooks `useTurnos` | Cumple |
| III. Capas y SOLID | Controller → Service → Repository → Entity, DTO como único contrato externo; frontend separado en componentes, hooks y servicios de API | Cumple |
| IV. DRY | Jornada y disponibilidad solo en `JornadaHabitual`/`DisponibilidadService`; el frontend no replica reglas | Cumple |
| V. Pruebas (NON-NEGOTIABLE) | Unitarias de reglas críticas, integración de endpoints y persistencia con PostgreSQL real, pruebas de permisos por rol, Vitest en flujos | Cumple |
| VI. Estructura y decisiones documentadas | Estructura según la arquitectura propuesta; decisiones en [research.md](research.md) | Cumple |
| VII. Gobernanza del modelo de datos | Migraciones `V1` y `V2` + `docs/modelo-datos.md` ([data-model.md](data-model.md)) | Cumple con enmienda |
| Pila tecnológica | Flyway, Bean Validation, OAuth2 Resource Server (JWT), React Router, Vite y TypeScript no figuran en la pila | Requiere enmienda |
| Modelo de permisos (deny-by-default) | Cada endpoint declara sus roles; el resto se deniega | Cumple |
| Infraestructura | PENDIENTE en la constitución; este plan no fija proveedor (lo trata `002`) | Cumple |

**Re-evaluación post-diseño**: sin cambios; los artefactos de Fase 1 mantienen el cumplimiento. Las
únicas desviaciones (dependencias nuevas) están justificadas abajo.

## Project Structure

### Documentation (this feature)

```text
specs/001-reserva-turnos/
├── plan.md              # Este archivo
├── research.md          # Fase 0
├── data-model.md        # Fase 1
├── quickstart.md        # Fase 1
├── contracts/
│   └── reserva-turnos.openapi.yaml
└── tasks.md             # Fase 2 (/speckit-tasks; no creado por /speckit-plan)
```

### Source Code (repository root)

```text
backend/
├── pom.xml
├── src/main/java/ar/edu/ipm/ulicut/
│   ├── UlicutApplication.java
│   ├── controller/      # ClienteController, SesionController, UsuarioController,
│   │                    # PeluqueroController, ServicioController, TurnoController
│   ├── service/         # ClienteService, PeluqueroService, SesionService, UsuarioService,
│   │                    # ServicioService, TurnoService, DisponibilidadService
│   ├── repository/      # UsuarioRepository, ServicioRepository, TurnoRepository,
│   │                    # TokenRevocadoRepository
│   ├── entity/          # Usuario, Servicio, Turno, TokenRevocado
│   ├── dto/             # solicitudes y respuestas según el contrato OpenAPI
│   ├── config/          # SeguridadConfig, JwtConfig, RelojConfig, JornadaHabitual,
│   │                    # AdministradorInicialInicializador
│   └── exception/       # excepciones de negocio y ManejadorGlobalExcepciones
├── src/main/resources/
│   ├── application.properties
│   └── db/migration/    # V1__usuarios_y_servicios.sql, V2__turnos_y_sesiones.sql
└── src/test/java/ar/edu/ipm/ulicut/
    ├── service/         # unitarias (Mockito, Clock fijo)
    └── integration/     # PostgreSQL embebido: endpoints, persistencia, permisos, concurrencia

frontend/
├── package.json
├── src/
│   ├── pages/           # InicioSesion, Registro, ReservaTurno, HistorialTurnos,
│   │                    # AgendaPeluquero, PanelAdmin
│   ├── components/      # GrillaHorarios, FormularioRegistro, TablaTurnos, RutaProtegida, ...
│   ├── hooks/           # useAutenticacion, useTurnos, useHorariosDisponibles, ...
│   ├── services/        # clienteApi, sesionesService, turnosService, peluquerosService, ...
│   ├── context/         # AutenticacionContext
│   └── types/           # tipos de la API
└── tests/               # Vitest + React Testing Library

docs/
└── modelo-datos.md      # documentación del modelo (Principio VII)
```

**Structure Decision**: aplicación web con `backend/` (Spring Boot en capas) y `frontend/` (React
SPA), según la arquitectura propuesta de la constitución. Los nombres y rutas coinciden con los que
usa `003-abm-turnos-disponibles` (`DisponibilidadService`, `TurnoService`, `RelojConfig`,
`SeguridadConfig`, migración `V3`).

## Complexity Tracking

| Violation | Why Needed | Simpler Alternative Rejected Because |
|-----------|------------|-------------------------------------|
| Flyway (no listado en la pila) | Principio VII exige migraciones versionadas y aplicadas de forma ordenada | Scripts SQL manuales: sin garantía de orden ni de estado aplicado. Requiere enmienda (ya prevista en `003`) |
| `spring-boot-starter-oauth2-resource-server` y `spring-boot-starter-validation` | JWT firmado verificado por Spring Security y validación declarativa de DTO | Implementar JWT/validaciones a mano: más código y más riesgo de seguridad; ambos son módulos del ecosistema Spring ya adoptado |
| React Router, Vite y TypeScript | Rutas protegidas por rol, herramienta de compilación de la SPA y tipado de contratos (la constitución prevé carpeta `types/`) | Navegación manual y JavaScript sin tipos: más propenso a errores en 7 pantallas con permisos por rol |
| Tabla `tokens_revocados` (estado mínimo en servidor) | Cierre de sesión efectivo (User Story 4, escenario 3) con API sin sesión HTTP | JWT sin revocación: el token seguiría siendo válido tras cerrar sesión |
