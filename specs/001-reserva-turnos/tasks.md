# Tasks: Reserva de Turnos para Peluquería

**Input**: Documentos de diseño en `/specs/001-reserva-turnos/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/reserva-turnos.openapi.yaml, quickstart.md

**Tests**: INCLUIDOS. La constitución (Principio V, NON-NEGOTIABLE) exige pruebas automatizadas para
reglas críticas (reserva, solapamientos, permisos por rol) y de integración para endpoints y
persistencia.

**Organization**: Tareas agrupadas por historia de usuario para implementarlas y probarlas de forma
independiente.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: se puede ejecutar en paralelo (archivos distintos, sin dependencias pendientes)
- **[Story]**: historia de usuario de `spec.md` (US1 a US5)
- Rutas relativas a la raíz del repositorio. Paquete base del backend: `ar.edu.ipm.ulicut`
  (`backend/src/main/java/ar/edu/ipm/ulicut/` y `backend/src/test/java/ar/edu/ipm/ulicut/`).
- "`data-model.md` `Entidad.campo`" indica el campo cuyas restricciones canónicas debe respetar la tarea.
- Esta feature es la base de `002-despliegue-policloud` y `003-abm-turnos-disponibles`; los nombres
  de clases y rutas coinciden con los que ellas usan.

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Enmienda de la constitución e inicialización de los proyectos.

- [x] T001 Enmendar la constitución para incorporar a la pila tecnológica Flyway, `spring-boot-starter-validation`, `spring-boot-starter-oauth2-resource-server`, React Router, Vite y TypeScript (ver Complexity Tracking de `plan.md`) en `.specify/memory/constitution.md` mediante `/speckit-constitution`; conviene una única enmienda que cubra también lo que piden `002` y `003`
- [x] T002 Inicializar el proyecto Maven en `backend/pom.xml` (Java 21, Spring Boot 3.x; Web, Data JPA, Security, Validation, OAuth2 Resource Server, PostgreSQL, Flyway y `flyway-database-postgresql`; pruebas: `spring-boot-starter-test`, `spring-security-test`, Testcontainers PostgreSQL) con Maven Wrapper y la clase `backend/src/main/java/ar/edu/ipm/ulicut/UlicutApplication.java`
- [x] T003 Crear `backend/src/main/resources/application.properties`: datasource desde `SPRING_DATASOURCE_*`, `spring.jpa.hibernate.ddl-auto=validate`, Flyway habilitado, zona horaria `America/Argentina/Buenos_Aires`, sin valores por defecto para secretos (depende de T002)
- [x] T004 [P] Inicializar el frontend en `frontend/` (React 18, TypeScript, Vite, React Router, Vitest, React Testing Library, jsdom): `frontend/package.json`, `frontend/vite.config.ts`, `frontend/tsconfig.json`, `frontend/index.html`, `frontend/src/main.tsx`, `frontend/src/App.tsx` y `frontend/tests/setup.ts`
- [x] T005 [P] Agregar a `.gitignore` las rutas `backend/target/`, `frontend/node_modules/`, `frontend/dist/` y `.env`

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Modelo de datos, seguridad, errores, utilidades de prueba y base del frontend que usan todas las historias.

**CRITICAL**: Ninguna historia puede comenzar hasta completar esta fase.

- [x] T006 Crear la migración `backend/src/main/resources/db/migration/V1__usuarios_y_servicios.sql`: tabla `usuarios` con `data-model.md` `Usuario.id`, `Usuario.nombre`, `Usuario.apellido`, `Usuario.email`, `Usuario.contrasenia_hash`, `Usuario.es_peluquero`, `Usuario.es_admin`, `Usuario.creado_en`, `Usuario.actualizado_en`, más `uq_usuarios_email_minuscula`, `ck_usuarios_un_solo_rol` y `uq_usuarios_unico_admin`; tabla `servicios` con `data-model.md` `Servicio.id`, `Servicio.nombre`, `Servicio.precio` y los tres servicios iniciales
- [x] T007 Crear la migración `backend/src/main/resources/db/migration/V2__turnos_y_sesiones.sql`: tabla `turnos` con `data-model.md` `Turno.id`, `Turno.cliente_id`, `Turno.peluquero_id`, `Turno.servicio_id`, `Turno.fecha_hora_inicio`, `Turno.precio`, `Turno.estado`, `Turno.version`, `Turno.creado_en`, `Turno.actualizado_en`, los índices únicos parciales `uq_turnos_peluquero_inicio_reservado` y `uq_turnos_cliente_inicio_reservado` y los índices de consulta; tabla `tokens_revocados` con `data-model.md` `TokenRevocado.jti` y `TokenRevocado.expira_en` e `idx_tokens_revocados_expira_en` (depende de T006)
- [x] T008 [P] Crear `docs/modelo-datos.md` documentando tablas, restricciones, estado del turno y reglas de validación según `data-model.md` (Principio VII)
- [x] T009 [P] Crear la entidad `backend/src/main/java/ar/edu/ipm/ulicut/entity/Usuario.java` mapeando `data-model.md` `Usuario.nombre`, `Usuario.apellido`, `Usuario.email`, `Usuario.contrasenia_hash`, `Usuario.es_peluquero`, `Usuario.es_admin` y fechas de auditoría, con método para derivar el rol (`ADMIN`, `PELUQUERO`, `CLIENTE`)
- [x] T010 [P] Crear la entidad `backend/src/main/java/ar/edu/ipm/ulicut/entity/Servicio.java` mapeando `data-model.md` `Servicio.nombre` y `Servicio.precio`
- [x] T011 Crear la entidad `backend/src/main/java/ar/edu/ipm/ulicut/entity/Turno.java` mapeando `data-model.md` `Turno.cliente_id`, `Turno.peluquero_id`, `Turno.servicio_id`, `Turno.fecha_hora_inicio`, `Turno.precio`, `Turno.estado` (enum `EstadoTurno` con `RESERVADO` y `CANCELADO`) y `Turno.version` (`@Version`) (depende de T009, T010)
- [x] T012 [P] Crear la entidad `backend/src/main/java/ar/edu/ipm/ulicut/entity/TokenRevocado.java` mapeando `data-model.md` `TokenRevocado.jti` y `TokenRevocado.expira_en`
- [x] T013 Crear los repositorios base `UsuarioRepository.java`, `ServicioRepository.java`, `TurnoRepository.java` y `TokenRevocadoRepository.java` en `backend/src/main/java/ar/edu/ipm/ulicut/repository/` (depende de T009, T010, T011, T012)
- [x] T014 [P] Crear en `backend/src/main/java/ar/edu/ipm/ulicut/exception/` una excepción base de negocio con código y estado HTTP, las excepciones `EmailDuplicadoException`, `CredencialesInvalidasException`, `FechaPasadaException`, `FueraDeJornadaException`, `HorarioNoDisponibleException`, `ClienteConTurnoSimultaneoException`, `TurnoNoCancelableException`, `TurnoYaCanceladoException` y `RecursoNoEncontradoException`, y `ManejadorGlobalExcepciones.java` que las mapea a las respuestas y códigos de `Error` del contrato OpenAPI (incluida la validación de DTO)
- [x] T015 [P] Crear `backend/src/main/java/ar/edu/ipm/ulicut/config/RelojConfig.java` con un bean `Clock` en `America/Argentina/Buenos_Aires`
- [x] T016 [P] Crear `backend/src/main/java/ar/edu/ipm/ulicut/config/JornadaHabitual.java` con los días (lunes a sábado), las franjas `[10:00,12:00)` y `[14:00,19:00)` y la duración de 1 hora como única fuente de la jornada (Principio IV)
- [x] T017 [P] Crear `backend/src/main/java/ar/edu/ipm/ulicut/config/PropiedadesUlicut.java` (`@ConfigurationProperties` validadas): `ULICUT_JWT_SECRETO`, `ULICUT_ADMIN_EMAIL`, `ULICUT_ADMIN_CONTRASENIA`, nombre y apellido del administrador; el arranque falla nombrando la propiedad faltante, sin mostrar valores
- [x] T018 Crear `backend/src/main/java/ar/edu/ipm/ulicut/config/JwtConfig.java` (codificador y decodificador HS256 con `PropiedadesUlicut`, vigencia de 8 horas, `jti` por token y validador que rechaza `jti` presentes en `tokens_revocados`) y `SeguridadConfig.java` (sin estado, BCrypt, roles desde el claim `roles`, seguridad por método, deny-by-default y permitir solo `POST /api/clientes` y `POST /api/sesiones`) (depende de T013, T014, T017)
- [x] T019 [P] Crear los DTOs comunes `PersonaResumen.java`, `ServicioRespuesta.java` y `UsuarioRespuesta.java` y `ErrorRespuesta.java` en `backend/src/main/java/ar/edu/ipm/ulicut/dto/` según el contrato OpenAPI
- [x] T020 [P] Crear `backend/src/test/java/ar/edu/ipm/ulicut/integration/BaseIntegracionTest.java`: PostgreSQL de Testcontainers con migraciones aplicadas, `Clock` fijo reemplazable, y utilidades para crear administrador, peluqueros y clientes y obtener sus tokens
- [x] T021 [P] Crear `frontend/src/types/api.ts` con los tipos del contrato (`Usuario`, `Turno`, `Servicio`, `HorarioDisponible`, `ErrorApi`, etc.) y `frontend/src/services/clienteApi.ts` (envoltorio de `fetch` con URL base, cabecera `Authorization` y manejo del error con `codigo` y `mensaje`)
- [x] T022 [P] Crear `frontend/src/context/AutenticacionContext.tsx` y `frontend/src/hooks/useAutenticacion.ts`: token y usuario en `sessionStorage`, rol derivado de `esAdmin`/`esPeluquero`, cierre de sesión local (depende de T021)
- [x] T023 Crear `frontend/src/components/RutaProtegida.tsx` (redirige a inicio de sesión si no hay sesión o a una pantalla de acceso denegado si el rol no corresponde) y el esqueleto de rutas por rol en `frontend/src/App.tsx` (depende de T022)

**Checkpoint**: base lista; las historias pueden comenzar.

---

## Phase 3: User Story 1 - Registro e inicio de sesión de usuarios (Priority: P1) 🎯 MVP

**Goal**: Una persona se registra como cliente, inicia sesión y el sistema la reconoce con su rol; el administrador inicial existe y los peluqueros pueden iniciar sesión.

**Independent Test**: `quickstart.md` paso 1: registrar un cliente, iniciar sesión, ver `esPeluquero=false`/`esAdmin=false`, rechazo de credenciales inválidas con mensaje genérico y administrador inicial operativo.

### Tests for User Story 1 ⚠️ (escribir primero; deben fallar antes de implementar)

- [x] T024 [P] [US1] Prueba unitaria de `ClienteService.registrar` en `backend/src/test/java/ar/edu/ipm/ulicut/service/ClienteServiceTest.java`: crea con `es_peluquero` y `es_admin` falsos, guarda el email en minúsculas, hashea la contraseña, rechaza email duplicado sin distinguir mayúsculas e ignora cualquier intento de fijar rol
- [ ] T025 [P] [US1] Prueba unitaria de `SesionService.iniciarSesion` en `backend/src/test/java/ar/edu/ipm/ulicut/service/SesionServiceTest.java`: emite token con `sub`, `roles` y `jti`; email inexistente y contraseña incorrecta producen la misma excepción y mensaje
- [x] T026 [P] [US1] Prueba de integración en `backend/src/test/java/ar/edu/ipm/ulicut/integration/RegistroSesionIT.java`: `POST /api/clientes` 201/400/409; `POST /api/sesiones` 200/401; `GET /api/usuarios/actual` devuelve los flags correctos para cliente, peluquero y administrador; el registro público no puede crear peluqueros ni administradores
- [x] T027 [P] [US1] Prueba de integración del administrador inicial en `backend/src/test/java/ar/edu/ipm/ulicut/integration/AdministradorInicialIT.java`: se crea si no existe, un reinicio no crea otro ni pisa la contraseña existente, y el índice único impide un segundo administrador
- [x] T028 [P] [US1] Pruebas de componente `frontend/tests/Registro.test.tsx` e `frontend/tests/InicioSesion.test.tsx` (validación de campos, envío, mensajes de error de la API, redirección según rol)

### Implementation for User Story 1

- [x] T029 [P] [US1] Crear los DTOs `RegistroSolicitud.java`, `InicioSesionSolicitud.java` y `SesionRespuesta.java` en `backend/src/main/java/ar/edu/ipm/ulicut/dto/` con validaciones según `data-model.md` `Usuario.nombre`, `Usuario.apellido`, `Usuario.email` y, para la contraseña, la regla de `Usuario.contrasenia_hash` (mínimo 8 caracteres antes de hashear); sin campos de rol
- [x] T030 [US1] Crear `backend/src/main/java/ar/edu/ipm/ulicut/service/ClienteService.java` con `registrar` (fija `data-model.md` `Usuario.es_peluquero` y `Usuario.es_admin` en falso, normaliza `Usuario.email`, hashea con BCrypt a `Usuario.contrasenia_hash`, mapea la violación de unicidad a `EmailDuplicadoException`) (depende de T013, T014, T029)
- [x] T031 [US1] Crear `backend/src/main/java/ar/edu/ipm/ulicut/service/SesionService.java` con `iniciarSesion` (verifica credenciales con mensaje genérico, emite el JWT con `jti` y vigencia de 8 horas y devuelve `SesionRespuesta`) (depende de T018, T029)
- [x] T032 [US1] Crear `backend/src/main/java/ar/edu/ipm/ulicut/service/UsuarioService.java` con `obtenerPerfil(usuarioAutenticado)` que devuelve `UsuarioRespuesta` con `esPeluquero` y `esAdmin` (depende de T013, T019)
- [x] T033 [US1] Crear `ClienteController.java` (`POST /api/clientes`, 201), `SesionController.java` (`POST /api/sesiones`) y `UsuarioController.java` (`GET /api/usuarios/actual`) en `backend/src/main/java/ar/edu/ipm/ulicut/controller/` según el contrato (depende de T030, T031, T032)
- [x] T034 [US1] Crear `backend/src/main/java/ar/edu/ipm/ulicut/config/AdministradorInicialInicializador.java` (`ApplicationRunner`): si no existe usuario con `data-model.md` `Usuario.es_admin` verdadero, crea el administrador con `PropiedadesUlicut` (con `Usuario.es_peluquero` falso); nunca modifica uno existente (depende de T013, T017)
- [x] T035 [P] [US1] Crear `frontend/src/services/sesionesService.ts` (iniciar sesión) y `frontend/src/services/clientesService.ts` (registrar) usando `clienteApi.ts` (depende de T021)
- [x] T036 [P] [US1] Crear `frontend/src/components/FormularioRegistro.tsx` y `frontend/src/pages/Registro.tsx` (nombre, apellido, email, contraseña; mensaje de email ya en uso) (depende de T035)
- [x] T037 [P] [US1] Crear `frontend/src/pages/InicioSesion.tsx` (email y contraseña, mensaje de credenciales inválidas, guarda la sesión en el contexto) (depende de T035, T022)
- [x] T038 [US1] Conectar en `frontend/src/App.tsx` las rutas `/registro` e `/inicio-sesion` y la redirección posterior al inicio de sesión según el rol (depende de T036, T037, T023)

**Checkpoint**: US1 funcional y verificable por separado (MVP).

---

## Phase 4: User Story 2 - Reserva de un nuevo turno (Priority: P1)

**Goal**: El cliente elige peluquero, día, horario disponible y servicio, y reserva un turno sin solapamientos.

**Independent Test**: `quickstart.md` pasos 3 y 4: ver horarios libres, reservar con el precio del servicio y comprobar los rechazos por horario ocupado, turno simultáneo, fuera de jornada y fecha pasada.

### Tests for User Story 2 ⚠️

- [x] T039 [P] [US2] Prueba unitaria de `DisponibilidadService` con `Clock` fijo en `backend/src/test/java/ar/edu/ipm/ulicut/service/DisponibilidadServiceTest.java`: lunes a sábado devuelve inicios 10, 11, 14, 15, 16, 17 y 18 h; domingo y fechas pasadas devuelven vacío; hoy solo horarios futuros; excluye turnos `RESERVADO` y no excluye `CANCELADO`
- [x] T040 [P] [US2] Prueba unitaria de `TurnoService.reservar` en `backend/src/test/java/ar/edu/ipm/ulicut/service/TurnoServiceReservaTest.java`: precio igual al del servicio; rechaza 13:00, 19:00, 09:00, domingo y minutos distintos de 0 (`FueraDeJornadaException`), fecha pasada, horario ocupado, cliente con turno simultáneo con otro peluquero, peluquero inexistente o sin `es_peluquero`, servicio inexistente y usuarios que no son clientes
- [x] T041 [P] [US2] Prueba de integración en `backend/src/test/java/ar/edu/ipm/ulicut/integration/ReservaTurnoIT.java`: `GET /api/servicios`, `GET /api/peluqueros`, `GET /api/peluqueros/{id}/horarios-disponibles` y `POST /api/turnos` con 201/400/401/403/404/409; dos reservas simultáneas del mismo peluquero y horario: una 201 y otra 409; con un tercer peluquero creado por datos el sistema funciona sin cambios (SC-005)
- [x] T042 [P] [US2] Prueba de componente `frontend/tests/ReservaTurno.test.tsx`: elegir peluquero, día, horario y servicio, confirmar, y mostrar el mensaje cuando la API responde 409

### Implementation for User Story 2

- [x] T043 [P] [US2] Crear los DTOs `ReservaSolicitud.java` (`peluqueroId`, `fechaHoraInicio`, `servicioId`, `clienteId` opcional), `TurnoRespuesta.java` (con `esPasado`) y `HorarioDisponibleRespuesta.java` en `backend/src/main/java/ar/edu/ipm/ulicut/dto/` según el contrato
- [x] T044 [US2] Agregar a `backend/src/main/java/ar/edu/ipm/ulicut/repository/TurnoRepository.java` las consultas: existencia de turno `RESERVADO` por peluquero e inicio (`data-model.md` `Turno.peluquero_id`, `Turno.fecha_hora_inicio`, `Turno.estado`), existencia por cliente e inicio (`Turno.cliente_id`) y turnos reservados de un peluquero en un rango de fechas (depende de T013)
- [x] T045 [US2] Crear `backend/src/main/java/ar/edu/ipm/ulicut/service/DisponibilidadService.java` con `obtenerHorariosDisponibles(peluqueroId, fecha)` usando `JornadaHabitual`, `Clock` y las consultas de T044, y con `esHorarioDeJornada(inicio)` reutilizable por la reserva (depende de T016, T015, T044)
- [x] T046 [P] [US2] Crear `backend/src/main/java/ar/edu/ipm/ulicut/service/ServicioService.java` (`listar`) (depende de T013, T019)
- [x] T047 [P] [US2] Crear `backend/src/main/java/ar/edu/ipm/ulicut/service/PeluqueroService.java` con `listarResumen` y `obtenerPeluqueroValido(id)` (solo usuarios con `data-model.md` `Usuario.es_peluquero` verdadero) (depende de T013, T019)
- [x] T048 [US2] Crear `backend/src/main/java/ar/edu/ipm/ulicut/service/TurnoService.java` con `reservar` para el rol `CLIENTE`: valida peluquero, servicio, jornada, fecha futura, disponibilidad y turno simultáneo; copia el precio de `data-model.md` `Servicio.precio` a `Turno.precio`; fija `Turno.cliente_id` desde el usuario autenticado, `Turno.estado` en `RESERVADO`; mapea las violaciones de los índices únicos a `HorarioNoDisponibleException` o `ClienteConTurnoSimultaneoException` (depende de T045, T046, T047, T043)
- [x] T049 [P] [US2] Crear `backend/src/main/java/ar/edu/ipm/ulicut/controller/ServicioController.java` (`GET /api/servicios`, cualquier usuario autenticado) (depende de T046)
- [x] T050 [US2] Crear `backend/src/main/java/ar/edu/ipm/ulicut/controller/PeluqueroController.java` con `GET /api/peluqueros` y `GET /api/peluqueros/{peluqueroId}/horarios-disponibles?fecha=` (roles `CLIENTE` y `ADMIN`) (depende de T045, T047)
- [x] T051 [US2] Crear `backend/src/main/java/ar/edu/ipm/ulicut/controller/TurnoController.java` con `POST /api/turnos` (201; solo `CLIENTE` en esta historia) (depende de T048)
- [x] T052 [P] [US2] Crear `frontend/src/services/peluquerosService.ts`, `frontend/src/services/serviciosService.ts` y `frontend/src/services/turnosService.ts` (reservar) (depende de T021)
- [x] T053 [US2] Crear `frontend/src/hooks/useReservaTurno.ts` (estado de selección, carga de horarios, reserva y errores) y `frontend/src/hooks/useHorariosDisponibles.ts` (depende de T052)
- [x] T054 [P] [US2] Crear `frontend/src/components/GrillaHorarios.tsx` y `frontend/src/components/FormularioReserva.tsx` (peluquero, fecha de lunes a sábado, horario y servicio con precio) (depende de T053)
- [x] T055 [US2] Crear `frontend/src/pages/ReservaTurno.tsx` y registrar la ruta protegida para clientes en `frontend/src/App.tsx` (depende de T054, T023)

**Checkpoint**: US1 y US2 funcionan por separado.

---

## Phase 5: User Story 3 - Visualización de la agenda del peluquero (Priority: P2)

**Goal**: El peluquero ve solo sus turnos ocupados por día y horario.

**Independent Test**: `quickstart.md` paso 5: agenda con turnos propios, vacía sin turnos y sin turnos de otros peluqueros.

### Tests for User Story 3 ⚠️

- [ ] T056 [P] [US3] Prueba unitaria de `TurnoService.obtenerAgenda` en `backend/src/test/java/ar/edu/ipm/ulicut/service/TurnoServiceAgendaTest.java`: solo `RESERVADO` propios, ordenados por día y hora, sin cancelados ni de otros peluqueros, con filtro opcional por fecha
- [x] T057 [P] [US3] Prueba de integración en `backend/src/test/java/ar/edu/ipm/ulicut/integration/AgendaPeluqueroIT.java`: `GET /api/turnos/agenda` 200 con datos, `[]` sin turnos, sin email del cliente en la respuesta, 403 para cliente y administrador, 401 sin sesión
- [x] T058 [P] [US3] Prueba de componente `frontend/tests/AgendaPeluquero.test.tsx` (lista por día y hora; mensaje "no tenés turnos ocupados")

### Implementation for User Story 3

- [x] T059 [US3] Agregar a `backend/src/main/java/ar/edu/ipm/ulicut/repository/TurnoRepository.java` la consulta de turnos `RESERVADO` de un peluquero (`data-model.md` `Turno.peluquero_id`, `Turno.estado`) ordenados por `Turno.fecha_hora_inicio`, con filtro opcional por día (depende de T044)
- [x] T060 [P] [US3] Crear `backend/src/main/java/ar/edu/ipm/ulicut/dto/TurnoAgenda.java` (id, inicio, fin, nombre y apellido del cliente, servicio; sin email) según el contrato
- [x] T061 [US3] Agregar `obtenerAgenda(peluqueroAutenticado, fecha)` a `backend/src/main/java/ar/edu/ipm/ulicut/service/TurnoService.java` (depende de T059, T060, T048)
- [x] T062 [US3] Agregar `GET /api/turnos/agenda` (solo `PELUQUERO`) a `backend/src/main/java/ar/edu/ipm/ulicut/controller/TurnoController.java` (depende de T061, T051)
- [x] T063 [P] [US3] Agregar `obtenerAgenda` a `frontend/src/services/turnosService.ts` (depende de T052)
- [x] T064 [US3] Crear `frontend/src/components/ListaAgenda.tsx` y `frontend/src/pages/AgendaPeluquero.tsx` y registrar la ruta protegida para peluqueros en `frontend/src/App.tsx` (depende de T063, T023)

**Checkpoint**: US1 a US3 funcionan por separado.

---

## Phase 6: User Story 4 - Historial, cancelación y cierre de sesión del cliente (Priority: P3)

**Goal**: El cliente ve su historial completo, cancela turnos futuros propios (liberando el horario) y cierra sesión.

**Independent Test**: `quickstart.md` pasos 6 y 7: historial con estados y `esPasado`, cancelación y reaparición del horario, rechazos de cancelación ajena o pasada, y token inválido tras cerrar sesión.

### Tests for User Story 4 ⚠️

- [x] T065 [P] [US4] Prueba unitaria de historial y cancelación en `backend/src/test/java/ar/edu/ipm/ulicut/service/TurnoServiceCancelacionTest.java`: historial propio con todos los estados y `esPasado`, más recientes primero; cancela propio y futuro; rechaza turno ajeno, pasado (`TurnoNoCancelableException`) y ya cancelado (`TurnoYaCanceladoException`); el horario vuelve a ofrecerse
- [ ] T066 [P] [US4] Prueba unitaria de `SesionService.cerrarSesion` en `backend/src/test/java/ar/edu/ipm/ulicut/service/SesionServiceCierreTest.java`: registra el `jti` con su vencimiento y la purga elimina los vencidos
- [x] T067 [P] [US4] Prueba de integración en `backend/src/test/java/ar/edu/ipm/ulicut/integration/HistorialCancelacionIT.java`: `GET /api/turnos/mios` (vacío, sin turnos ajenos), `POST /api/turnos/{id}/cancelacion` 200/403/404/409, el horario reaparece en la disponibilidad y no existe ningún endpoint de modificación de turnos
- [x] T068 [P] [US4] Prueba de integración en `backend/src/test/java/ar/edu/ipm/ulicut/integration/CierreSesionIT.java`: `DELETE /api/sesiones/actual` 204 y el mismo token después devuelve 401
- [x] T069 [P] [US4] Prueba de componente `frontend/tests/HistorialTurnos.test.tsx` (turnos cancelados marcados, botón cancelar solo en turnos futuros reservados, cerrar sesión limpia el contexto)

### Implementation for User Story 4

- [x] T070 [US4] Agregar a `backend/src/main/java/ar/edu/ipm/ulicut/repository/TurnoRepository.java` la consulta de turnos de un cliente (`data-model.md` `Turno.cliente_id`) ordenados por `Turno.fecha_hora_inicio` descendente (depende de T044)
- [x] T071 [US4] Agregar `listarMisTurnos` y `cancelar` (reglas del cliente: propio, `Turno.estado` `RESERVADO` y `Turno.fecha_hora_inicio` futuro; cambia a `CANCELADO` con control de `Turno.version`) a `backend/src/main/java/ar/edu/ipm/ulicut/service/TurnoService.java` (depende de T070, T048)
- [x] T072 [US4] Agregar `cerrarSesion` a `backend/src/main/java/ar/edu/ipm/ulicut/service/SesionService.java` (guarda `data-model.md` `TokenRevocado.jti` y `TokenRevocado.expira_en`) y una tarea programada que purga los tokens revocados vencidos (depende de T031)
- [x] T073 [US4] Agregar `GET /api/turnos/mios` (solo `CLIENTE`) y `POST /api/turnos/{id}/cancelacion` a `backend/src/main/java/ar/edu/ipm/ulicut/controller/TurnoController.java` y `DELETE /api/sesiones/actual` (204) a `backend/src/main/java/ar/edu/ipm/ulicut/controller/SesionController.java` (depende de T071, T072)
- [x] T074 [P] [US4] Agregar `listarMisTurnos` y `cancelarTurno` a `frontend/src/services/turnosService.ts`, `cerrarSesion` a `frontend/src/services/sesionesService.ts` y crear `frontend/src/hooks/useTurnos.ts` (depende de T052, T035)
- [x] T075 [P] [US4] Crear `frontend/src/components/TablaTurnos.tsx` (día, horario, peluquero, servicio, precio, estado, acción cancelar) y `frontend/src/components/BarraNavegacion.tsx` con el botón "Cerrar sesión" (depende de T074)
- [x] T076 [US4] Crear `frontend/src/pages/HistorialTurnos.tsx`, registrar la ruta para clientes y mostrar `BarraNavegacion` en el diseño de `frontend/src/App.tsx` (depende de T075, T023)

**Checkpoint**: US1 a US4 funcionan por separado.

---

## Phase 7: User Story 5 - Panel de administración (Priority: P4)

**Goal**: El administrador ve usuarios y turnos, da de alta peluqueros, crea turnos en nombre de un cliente y cancela cualquier turno; no puede modificarlos.

**Independent Test**: `quickstart.md` pasos 2 y 8: alta de peluqueros, listados con filtros, turno creado en nombre de un cliente, cancelación de turnos ajenos y acceso denegado a los demás roles.

### Tests for User Story 5 ⚠️

- [ ] T077 [P] [US5] Prueba unitaria de `PeluqueroService.crear` en `backend/src/test/java/ar/edu/ipm/ulicut/service/PeluqueroServiceTest.java`: `es_peluquero` verdadero, email duplicado rechazado, contraseña hasheada
- [x] T078 [P] [US5] Prueba unitaria del rol administrador en `backend/src/test/java/ar/edu/ipm/ulicut/service/TurnoServiceAdminTest.java`: reserva en nombre de un cliente con las mismas reglas (cliente obligatorio, existente y sin flags de peluquero/admin), cancela cualquier turno `RESERVADO` incluso pasado, rechaza uno ya cancelado, y lista todos los turnos con filtros
- [x] T079 [P] [US5] Prueba de integración en `backend/src/test/java/ar/edu/ipm/ulicut/integration/PanelAdminIT.java`: `GET /api/usuarios`, `GET /api/clientes`, `GET /api/turnos` con filtros; `POST /api/peluqueros` 201/400/403/409; el peluquero creado inicia sesión con `esPeluquero=true`; `POST /api/turnos` con `clienteId`; cancelación de turno ajeno; 403 para cliente y peluquero; sin endpoint de modificación
- [x] T080 [P] [US5] Prueba de integración en `backend/src/test/java/ar/edu/ipm/ulicut/integration/CambioContraseniaIT.java`: `PUT /api/usuarios/actual/contrasenia` 204/400/401 y verificación de que la contraseña anterior deja de funcionar
- [x] T081 [P] [US5] Prueba de componente `frontend/tests/PanelAdmin.test.tsx` (listas de usuarios y turnos, alta de peluquero, creación de turno para un cliente, cancelación)

### Implementation for User Story 5

- [x] T082 [US5] Agregar `listarUsuarios` y `listarClientes` a `backend/src/main/java/ar/edu/ipm/ulicut/service/UsuarioService.java` (depende de T032)
- [x] T083 [US5] Agregar `crear` a `backend/src/main/java/ar/edu/ipm/ulicut/service/PeluqueroService.java`: fija `data-model.md` `Usuario.es_peluquero` en verdadero y `Usuario.es_admin` en falso, reutiliza la normalización y el hash de `ClienteService` (extraer a un componente compartido si hace falta, Principio IV) (depende de T047, T030)
- [x] T084 [US5] Extender `TurnoService.reservar` en `backend/src/main/java/ar/edu/ipm/ulicut/service/TurnoService.java` para el rol `ADMIN`: `clienteId` obligatorio, cliente existente (sin `Usuario.es_peluquero` ni `Usuario.es_admin`), mismas reglas y mismos índices únicos (depende de T048)
- [x] T085 [US5] Extender `TurnoService.cancelar` en `backend/src/main/java/ar/edu/ipm/ulicut/service/TurnoService.java` para el rol `ADMIN`: cualquier turno `RESERVADO`, también pasado (depende de T071)
- [x] T086 [US5] Agregar la consulta con filtros opcionales (`Turno.peluquero_id`, `Turno.cliente_id`, día de `Turno.fecha_hora_inicio`, `Turno.estado`) a `backend/src/main/java/ar/edu/ipm/ulicut/repository/TurnoRepository.java` y `listarTodos` a `backend/src/main/java/ar/edu/ipm/ulicut/service/TurnoService.java` (depende de T070, T085)
- [x] T087 [US5] Agregar `cambiarContrasenia` a `backend/src/main/java/ar/edu/ipm/ulicut/service/UsuarioService.java` (verifica la actual, valida la nueva según `data-model.md` `Usuario.contrasenia_hash`) y el DTO `CambioContraseniaSolicitud.java` en `backend/src/main/java/ar/edu/ipm/ulicut/dto/` (depende de T082)
- [x] T088 [US5] Agregar los endpoints de administración según el contrato: `GET /api/clientes` en `ClienteController.java`, `GET /api/usuarios` y `PUT /api/usuarios/actual/contrasenia` en `UsuarioController.java`, `POST /api/peluqueros` en `PeluqueroController.java` y `GET /api/turnos` en `TurnoController.java`, y habilitar el rol `ADMIN` en `POST /api/turnos` y `POST /api/turnos/{id}/cancelacion` (depende de T082, T083, T084, T085, T086, T087)
- [x] T089 [P] [US5] Crear `frontend/src/services/usuariosService.ts` y extender `frontend/src/services/peluquerosService.ts` (crear) y `frontend/src/services/turnosService.ts` (listar todos, reservar con `clienteId`); crear `frontend/src/hooks/usePanelAdmin.ts` (depende de T052, T074)
- [x] T090 [P] [US5] Crear `frontend/src/components/TablaUsuarios.tsx`, `frontend/src/components/FormularioPeluquero.tsx` y `frontend/src/components/FormularioTurnoAdmin.tsx` (cliente, peluquero, día, horario con `GrillaHorarios` y servicio) (depende de T089, T054)
- [x] T091 [US5] Crear `frontend/src/pages/PanelAdmin.tsx` (usuarios, turnos con filtros y cancelación, alta de peluquero y creación de turno) y registrar la ruta protegida `/admin` solo para administrador en `frontend/src/App.tsx` (depende de T090, T075, T023)
- [x] T092 [US5] Crear `frontend/src/pages/CambioContrasenia.tsx` (disponible para cualquier usuario autenticado, útil para peluqueros recién creados) y su ruta en `frontend/src/App.tsx` (depende de T089, T023)

**Checkpoint**: las cinco historias funcionan por separado.

---

## Phase 8: Polish & Cross-Cutting Concerns

- [x] T093 [P] Prueba de seguridad en `backend/src/test/java/ar/edu/ipm/ulicut/integration/SeguridadPorRolIT.java`: matriz de todos los endpoints del contrato por rol (administrador, peluquero, cliente, sin sesión), con denegación por defecto
- [x] T094 [P] Verificar que respuestas, códigos de estado y códigos de error implementados coinciden con `specs/001-reserva-turnos/contracts/reserva-turnos.openapi.yaml`, ajustando código o contrato según corresponda
- [x] T095 [P] Revisar que ningún log ni respuesta incluya contraseñas, hashes ni tokens en `backend/src/main/java/ar/edu/ipm/ulicut/` y agregar registros de auditoría mínimos (inicio de sesión fallido sin datos sensibles, alta de peluquero, cancelaciones)
- [x] T096 [P] Documentar en `README.md` cómo ejecutar backend y frontend en local y correr las pruebas (según `quickstart.md`)
- [x] T097 Ejecutar toda la suite (`cd backend && ./mvnw verify` y `cd frontend && npm test`) y corregir fallas
- [ ] T098 Ejecutar la validación manual de `specs/001-reserva-turnos/quickstart.md` (pasos 1 a 10) y registrar discrepancias

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: T001 primero (bloquea T002 y T004); T003 tras T002; T005 en paralelo.
- **Foundational (Phase 2)**: depende de Setup y bloquea todas las historias. Orden interno: T006 → T007; T009, T010 → T011; T012; T013 tras T009–T012; T014, T015, T016, T017, T019, T020, T021 en paralelo; T018 tras T013, T014, T017; T022 tras T021; T023 tras T022.
- **User Stories (Phase 3+)**: dependen de Foundational. Por archivos compartidos (`TurnoService`, `TurnoController`, `TurnoRepository`, `turnosService.ts`, `App.tsx`) se recomienda el orden US1 → US2 → US3 → US4 → US5.
- **Polish (Phase 8)**: depende de las historias deseadas.

### User Story Dependencies

- **US1 (P1)**: tras Foundational; sin otras historias.
- **US2 (P1)**: tras Foundational; necesita un cliente autenticado (usa la infraestructura de US1 para obtener tokens; las pruebas de integración pueden crearlos por datos).
- **US3 (P2)**: tras Foundational; reutiliza `TurnoService`/`TurnoController` de US2.
- **US4 (P3)**: tras Foundational; reutiliza `TurnoService`/`SesionService` de US2 y US1.
- **US5 (P4)**: tras Foundational; extiende `TurnoService`, controladores y frontend de US2 a US4.

### Within Each User Story

- Pruebas primero y verificar que fallan; luego repositorio → servicio → controlador → frontend.

## Parallel Opportunities

- Setup: T004 y T005.
- Foundational: T008, T009, T010, T012, T014 a T017, T019 a T021.
- Todas las pruebas de cada historia (marcadas [P]) en paralelo.
- Frontend y backend de una misma historia pueden avanzar en paralelo una vez definidos los contratos (T019, T021).

### Parallel Example: User Story 1

```bash
# Pruebas de US1 en paralelo:
Task: "T024 ClienteServiceTest"
Task: "T025 SesionServiceTest"
Task: "T026 RegistroSesionIT"
Task: "T027 AdministradorInicialIT"
Task: "T028 Registro.test.tsx e InicioSesion.test.tsx"

# Frontend de US1 en paralelo con el backend (tras T021/T035):
Task: "T036 FormularioRegistro.tsx y Registro.tsx"
Task: "T037 InicioSesion.tsx"
```

---

## Implementation Strategy

### MVP First (US1 y US2)

El valor central del sistema es reservar turnos; US1 sola solo identifica usuarios. Para un MVP
demostrable:

1. Phase 1 (T001 a T005) y Phase 2 (T006 a T023).
2. Phase 3: US1 (T024 a T038) y validar `quickstart.md` paso 1.
3. Phase 4: US2 (T039 a T055) y validar pasos 3 y 4.
4. **Detenerse y validar** el flujo completo cliente: registro, inicio de sesión y reserva.

### Incremental Delivery

1. Fundación + US1 → identidad y roles.
2. + US2 → el negocio ya reemplaza la coordinación por WhatsApp (MVP funcional).
3. + US3 → los peluqueros ven su agenda.
4. + US4 → historial, cancelación y cierre de sesión.
5. + US5 → control administrativo.
6. Polish (T093 a T098); luego `003-abm-turnos-disponibles` y `002-despliegue-policloud`.
