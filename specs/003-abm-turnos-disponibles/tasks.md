# Tasks: ABM de Turnos Disponibles (Horarios Excepcionales)

**Input**: Documentos de diseño en `/specs/003-abm-turnos-disponibles/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/horarios-excepcionales.openapi.yaml, quickstart.md

**Tests**: INCLUIDOS. La constitución (Principio V, NON-NEGOTIABLE) exige pruebas automatizadas para
reglas críticas (solapamientos, permisos por rol, concurrencia) y pruebas de integración para los
endpoints y su persistencia.

**Organization**: Tareas agrupadas por historia de usuario para implementarlas y probarlas de forma
independiente.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: se puede ejecutar en paralelo (archivos distintos, sin dependencias pendientes)
- **[Story]**: historia de usuario de `spec.md` (US1 a US4)
- Todas las rutas son relativas a la raíz del repositorio. Abreviatura usada en este archivo:
  `JAVA` = `backend/src/main/java/ar/edu/ipm/ulicut` y `TEST` = `backend/src/test/java/ar/edu/ipm/ulicut`.
- "`data-model.md` `Entidad.campo`" indica el campo cuyas restricciones canónicas debe respetar la tarea.

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Verificar la base de `001-reserva-turnos` y preparar dependencias.

- [x] T001 Verificar que existe la base de `001-reserva-turnos` (carpetas `backend/` y `frontend/` con `Usuario`, `Turno`, `Servicio`, inicio de sesión, `DisponibilidadService` y servicio de reserva/cancelación de turnos). Si falta, implementar `001` primero: esta funcionalidad no puede construirse sin ella
- [x] T002 Enmendar la constitución para incorporar Flyway a la pila tecnológica (ver Complexity Tracking de `plan.md`) en `.specify/memory/constitution.md` mediante `/speckit-constitution`; debe quedar aprobada antes de T003
- [x] T003 [P] Agregar dependencias Flyway (`flyway-core`, `flyway-database-postgresql`) y de pruebas (PostgreSQL embebido de zonky) en `backend/pom.xml`
- [x] T004 [P] Configurar en `backend/src/main/resources/application.properties` Flyway habilitado con `spring.jpa.hibernate.ddl-auto=validate` y la zona horaria del negocio `America/Argentina/Buenos_Aires`

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Modelo de datos, entidades, seguridad y utilidades de prueba que necesitan todas las historias.

**CRITICAL**: Ninguna historia puede comenzar hasta completar esta fase.

- [x] T005 Crear la migración `backend/src/main/resources/db/migration/V3__horarios_excepcionales.sql` (ajustar el número de versión si `001` dejó otra secuencia): extensión `btree_gist`; tabla `horarios_excepcionales` con `data-model.md` `HorarioExcepcional.id`, `HorarioExcepcional.peluquero_id`, `HorarioExcepcional.fecha_hora_inicio`, `HorarioExcepcional.fecha_hora_fin`, `HorarioExcepcional.activo`, `HorarioExcepcional.creado_en`, `HorarioExcepcional.actualizado_en`; restricción `EXCLUDE` y `CHECK` de 1 hora; índice `idx_horarios_excepcionales_peluquero_inicio`; columna `data-model.md` `Turno.horario_excepcional_id` en `turnos` e índice único parcial `uq_turnos_horario_excepcional_reservado`
- [x] T006 [P] Actualizar `docs/modelo-datos.md` con la tabla `horarios_excepcionales`, la columna `turnos.horario_excepcional_id`, sus restricciones y el estado derivado (Principio VII), según `data-model.md`
- [x] T007 [P] Crear la entidad `HorarioExcepcional` en `backend/src/main/java/ar/edu/ipm/ulicut/entity/HorarioExcepcional.java` mapeando todos los campos de `data-model.md` `HorarioExcepcional` (columnas snake_case en español, `LocalDateTime`, `activo` por defecto `true`)
- [x] T008 Modificar `backend/src/main/java/ar/edu/ipm/ulicut/entity/Turno.java` agregando la relación opcional `horarioExcepcional` (`data-model.md` `Turno.horario_excepcional_id`, nula para horarios habituales) (depende de T007)
- [x] T009 Crear `backend/src/main/java/ar/edu/ipm/ulicut/repository/HorarioExcepcionalRepository.java` con: búsqueda del horario activo por peluquero e inicio con `PESSIMISTIC_WRITE`, búsqueda por id con `PESSIMISTIC_WRITE`, búsqueda de activos solapados de un peluquero (intervalo semiabierto `[inicio, fin)`) y existencia de turno reservado asociado (depende de T007, T008)
- [x] T010 [P] Crear DTOs en `backend/src/main/java/ar/edu/ipm/ulicut/dto/`: `HorarioExcepcionalSolicitud.java` (`peluqueroId`, `fechaHoraInicio`, ver `data-model.md` `HorarioExcepcional.fecha_hora_inicio`), `HorarioExcepcionalRespuesta.java`, `HorarioDisponibleRespuesta.java` y `ErrorRespuesta.java`, según el contrato OpenAPI
- [x] T011 [P] Crear excepciones de negocio en `backend/src/main/java/ar/edu/ipm/ulicut/exception/` (`FechaPasadaException`, `PeluqueroInexistenteException`, `SolapamientoJornadaHabitualException`, `SolapamientoHorarioExcepcionalException`, `HorarioReservadoException`) y mapearlas a 400/404/409 con los códigos de `ErrorRespuesta` en el manejador global de errores existente (o crearlo en `backend/src/main/java/ar/edu/ipm/ulicut/exception/ManejadorGlobalExcepciones.java`)
- [x] T012 [P] Reutilizar el bean `Clock` de `backend/src/main/java/ar/edu/ipm/ulicut/config/RelojConfig.java` (creado por `001`, zona `America/Argentina/Buenos_Aires`); crearlo solo si no existe
- [x] T013 Modificar `backend/src/main/java/ar/edu/ipm/ulicut/config/` (configuración de Spring Security de `001`) para que `/api/horarios-excepcionales/**` exija el rol `ADMIN` y el resto siga denegado por defecto
- [x] T014 [P] Crear la clase base de integración con PostgreSQL embebido (zonky) y migraciones Flyway aplicadas en `backend/src/test/java/ar/edu/ipm/ulicut/integration/BaseIntegracionTest.java`, con utilidades para crear administrador, peluquero y clientes y obtener sus tokens
- [x] T015 [P] Crear los tipos del frontend en `frontend/src/types/horarioExcepcional.ts` (`HorarioExcepcional`, `EstadoHorario`, `HorarioDisponible`, `ErrorApi`) según `contracts/horarios-excepcionales.openapi.yaml`

**Checkpoint**: base lista; las historias pueden comenzar.

---

## Phase 3: User Story 1 - Alta de turnos disponibles en horarios excepcionales (Priority: P1) 🎯 MVP

**Goal**: El administrador crea horarios excepcionales y los clientes los ven y pueden reservarlos.

**Independent Test**: Crear un horario un domingo como administrador (`quickstart.md` pasos 1 a 3) y comprobar que un cliente lo ve como `EXCEPCIONAL` y puede reservarlo.

### Tests for User Story 1 ⚠️ (escribir primero; deben fallar antes de implementar)

- [x] T016 [P] [US1] Prueba unitaria de `HorarioExcepcionalService.crear` en `backend/src/test/java/ar/edu/ipm/ulicut/service/HorarioExcepcionalServiceTest.java`: acepta domingo 20:17; acepta 12:00 (borde del descanso, sin solapamiento); rechaza solapamiento con jornada habitual (p. ej. lunes 10:30 y 09:30), inicio pasado, solapamiento con otro excepcional activo (incluido 18:30 vs 18:00), peluquero inexistente o sin `es_peluquero`, y segundos distintos de 0
- [x] T017 [P] [US1] Prueba unitaria de `DisponibilidadService.obtenerHorariosDisponibles` en `backend/src/test/java/ar/edu/ipm/ulicut/service/DisponibilidadServiceTest.java`: incluye excepcionales activos, libres y futuros con `origen = EXCEPCIONAL`; excluye reservados, dados de baja y pasados; mantiene los habituales
- [x] T018 [P] [US1] Prueba de integración del alta en `backend/src/test/java/ar/edu/ipm/ulicut/integration/HorarioExcepcionalAltaIT.java`: `POST /api/horarios-excepcionales` devuelve 201 (administrador), 400 `FECHA_PASADA`, 409 `SOLAPAMIENTO_JORNADA_HABITUAL`, 409 `SOLAPAMIENTO_HORARIO_EXCEPCIONAL`, 403 (cliente) y 401 (sin sesión); y dos altas simultáneas del mismo intervalo: solo una se confirma (SC-004)
- [x] T019 [P] [US1] Prueba de integración de reserva en `backend/src/test/java/ar/edu/ipm/ulicut/integration/ReservaHorarioExcepcionalIT.java`: el horario aparece en `GET /api/peluqueros/{id}/horarios-disponibles`; la reserva usa el precio del servicio sin recargo; un segundo cliente no puede reservar el mismo horario; un cliente no puede tener dos turnos con intervalos solapados (FR-024 de `001` por intervalo); el administrador puede crear el turno en nombre de un cliente
- [x] T020 [P] [US1] Prueba de componente `FormularioHorarioExcepcional` (selección de peluquero, fecha y hora; envío; muestra mensajes de error 400/409) en `frontend/tests/FormularioHorarioExcepcional.test.tsx`

### Implementation for User Story 1

- [x] T021 [US1] Extender `backend/src/main/java/ar/edu/ipm/ulicut/service/DisponibilidadService.java` con la regla de jornada habitual (lunes a sábado, `[10:00,12:00)` y `[14:00,19:00)`) para detectar solapamiento de un intervalo y con `obtenerHorariosDisponibles(peluqueroId, fecha)` que une habituales libres y excepcionales activos, libres y futuros, ordenados por inicio
- [x] T022 [US1] Crear `backend/src/main/java/ar/edu/ipm/ulicut/service/HorarioExcepcionalService.java` con `crear`: valida peluquero (`data-model.md` `HorarioExcepcional.peluquero_id`), `data-model.md` `HorarioExcepcional.fecha_hora_inicio` (futura con `Clock`, segundos = 0), calcula `data-model.md` `HorarioExcepcional.fecha_hora_fin` (+1 h), rechaza solapamientos (T021 y T009) y persiste con `activo = true` (depende de T009, T011, T012, T021)
- [x] T023 [US1] Crear `backend/src/main/java/ar/edu/ipm/ulicut/controller/HorarioExcepcionalController.java` con `POST /api/horarios-excepcionales` (201, DTOs de T010) (depende de T022)
- [x] T024 [US1] Modificar el servicio de reserva de turnos de `001` (`backend/src/main/java/ar/edu/ipm/ulicut/service/TurnoService.java`) para que, dado `peluqueroId + fechaHoraInicio`, resuelva si corresponde a un horario habitual o a un horario excepcional activo (bloqueo `PESSIMISTIC_WRITE`, T009), asocie `Turno.horarioExcepcional` y rechace si ya está reservado o fue dado de baja; el precio sigue siendo el del servicio elegido (depende de T008, T009)
- [x] T025 [US1] Modificar la validación de turnos simultáneos del cliente (`001` FR-024) en `backend/src/main/java/ar/edu/ipm/ulicut/service/TurnoService.java` y su consulta en el repositorio de turnos para comparar intervalos `[inicio, inicio + 1 h)` en vez de solo la hora de inicio (depende de T024)
- [x] T026 [US1] Modificar el controlador de `001` que expone `GET /api/peluqueros/{peluqueroId}/horarios-disponibles?fecha=` en `backend/src/main/java/ar/edu/ipm/ulicut/controller/` para devolver `HorarioDisponibleRespuesta` (inicio, fin, `origen`) usando `DisponibilidadService.obtenerHorariosDisponibles` (depende de T010, T021)
- [x] T027 [P] [US1] Crear `frontend/src/services/horariosExcepcionalesService.ts` (función `crearHorarioExcepcional`) y `frontend/src/hooks/useHorariosExcepcionales.ts` (estado de carga/error y acción `crear`) (depende de T015)
- [x] T028 [P] [US1] Crear `frontend/src/components/FormularioHorarioExcepcional.tsx` (peluquero, día, hora con precisión de minuto, mensajes de error en español) (depende de T015)
- [x] T029 [US1] Crear la página `frontend/src/pages/AdminHorariosExcepcionales.tsx` con el formulario de alta y registrarla en la ruta `/admin/horarios-excepcionales` del panel del administrador, restringida al rol administrador (depende de T027, T028)
- [x] T030 [US1] Adaptar la grilla de reserva del cliente de `001` en `frontend/src/pages/` y `frontend/src/components/` para usar el nuevo formato de horarios disponibles (`fechaHoraInicio`, `fechaHoraFin`, `origen`), mostrando horarios con minutos arbitrarios junto a los habituales y reservando por `peluqueroId + fechaHoraInicio` (depende de T026)

**Checkpoint**: US1 funcional y verificable por separado (MVP).

---

## Phase 4: User Story 2 - Consulta de turnos disponibles excepcionales (Priority: P2)

**Goal**: El administrador lista y filtra los horarios excepcionales con su estado.

**Independent Test**: Crear varios horarios, reservar uno y verificar el listado y los filtros (`quickstart.md` paso 4).

### Tests for User Story 2 ⚠️

- [x] T031 [P] [US2] Ampliar `backend/src/test/java/ar/edu/ipm/ulicut/service/HorarioExcepcionalServiceTest.java` con `listar`/`obtener`: filtros por peluquero, día y estado; estado derivado `LIBRE`/`RESERVADO` con `turnoId`; excluye dados de baja
- [x] T032 [P] [US2] Prueba de integración en `backend/src/test/java/ar/edu/ipm/ulicut/integration/HorarioExcepcionalConsultaIT.java`: `GET /api/horarios-excepcionales` (con y sin filtros, lista vacía), `GET /api/horarios-excepcionales/{id}` (200 y 404) y 403 para no administradores
- [x] T033 [P] [US2] Prueba de componente `TablaHorariosExcepcionales` (filas con peluquero, día, horario y estado; mensaje de lista vacía) en `frontend/tests/TablaHorariosExcepcionales.test.tsx`

### Implementation for User Story 2

- [x] T034 [US2] Agregar a `backend/src/main/java/ar/edu/ipm/ulicut/repository/HorarioExcepcionalRepository.java` la consulta de activos con filtros opcionales (peluquero, día, estado derivado por existencia de turno reservado asociado) (depende de T009)
- [x] T035 [US2] Agregar `listar` y `obtener` a `backend/src/main/java/ar/edu/ipm/ulicut/service/HorarioExcepcionalService.java` calculando `estado` y `turnoId` (depende de T034, T022)
- [x] T036 [US2] Agregar `GET /api/horarios-excepcionales` y `GET /api/horarios-excepcionales/{id}` a `backend/src/main/java/ar/edu/ipm/ulicut/controller/HorarioExcepcionalController.java` (depende de T035, T023)
- [x] T037 [P] [US2] Crear `frontend/src/components/TablaHorariosExcepcionales.tsx` (columnas peluquero, día, horario, estado; mensaje "todavía no hay horarios excepcionales") (depende de T015)
- [x] T038 [US2] Agregar `listarHorariosExcepcionales` a `frontend/src/services/horariosExcepcionalesService.ts` y la carga/filtros por peluquero y día a `frontend/src/hooks/useHorariosExcepcionales.ts` (depende de T027)
- [x] T039 [US2] Integrar la tabla y los filtros en `frontend/src/pages/AdminHorariosExcepcionales.tsx`, refrescando el listado tras cada alta (depende de T037, T038, T029)

**Checkpoint**: US1 y US2 funcionan por separado.

---

## Phase 5: User Story 3 - Modificación de un turno disponible excepcional libre (Priority: P3)

**Goal**: El administrador cambia día, hora o peluquero de un horario libre.

**Independent Test**: Crear un horario libre, modificarlo y verificar que los clientes ven solo el nuevo (`quickstart.md` pasos 5 y 7).

### Tests for User Story 3 ⚠️

- [x] T040 [P] [US3] Ampliar `backend/src/test/java/ar/edu/ipm/ulicut/service/HorarioExcepcionalServiceTest.java` con `modificar`: libre OK; reservado lanza `HorarioReservadoException`; rechaza solapamiento con jornada habitual u otros excepcionales (sin contarse a sí mismo) e inicio pasado
- [x] T041 [P] [US3] Prueba de integración en `backend/src/test/java/ar/edu/ipm/ulicut/integration/HorarioExcepcionalModificacionIT.java`: `PUT` 200/404/409 (`HORARIO_RESERVADO`, solapamientos); el cliente deja de ver el horario anterior; reserva y modificación simultáneas: solo una prevalece sin perder la reserva (FR-011)
- [x] T042 [P] [US3] Prueba de componente del modo edición en `frontend/tests/FormularioHorarioExcepcionalEdicion.test.tsx` (precarga datos, envía cambios, deshabilita edición si el estado es `RESERVADO`)

### Implementation for User Story 3

- [x] T043 [US3] Agregar `modificar` a `backend/src/main/java/ar/edu/ipm/ulicut/service/HorarioExcepcionalService.java`: bloqueo `PESSIMISTIC_WRITE` de la fila, rechazo si tiene turno reservado, mismas validaciones que el alta excluyendo el propio horario y actualización de `data-model.md` `HorarioExcepcional.fecha_hora_inicio`, `HorarioExcepcional.fecha_hora_fin`, `HorarioExcepcional.peluquero_id` y `HorarioExcepcional.actualizado_en` (depende de T022)
- [x] T044 [US3] Agregar `PUT /api/horarios-excepcionales/{id}` a `backend/src/main/java/ar/edu/ipm/ulicut/controller/HorarioExcepcionalController.java` (depende de T043, T036)
- [x] T045 [P] [US3] Agregar `modificarHorarioExcepcional` a `frontend/src/services/horariosExcepcionalesService.ts` y la acción `modificar` a `frontend/src/hooks/useHorariosExcepcionales.ts` (depende de T038)
- [x] T046 [US3] Agregar modo edición a `frontend/src/components/FormularioHorarioExcepcional.tsx` y acción "Modificar" (solo si está libre) en `frontend/src/components/TablaHorariosExcepcionales.tsx` y `frontend/src/pages/AdminHorariosExcepcionales.tsx` (depende de T045, T039)

**Checkpoint**: US1 a US3 funcionan por separado.

---

## Phase 6: User Story 4 - Baja de un turno disponible excepcional (Priority: P3)

**Goal**: El administrador elimina un horario libre; un horario reservado solo se elimina tras cancelar el turno.

**Independent Test**: Crear un horario libre, eliminarlo y verificar que ningún cliente lo ve; reservar otro, intentar eliminarlo (409), cancelar el turno y volver a eliminarlo (`quickstart.md` pasos 5 a 7).

### Tests for User Story 4 ⚠️

- [x] T047 [P] [US4] Ampliar `backend/src/test/java/ar/edu/ipm/ulicut/service/HorarioExcepcionalServiceTest.java` con `eliminar`: libre se marca `activo = false`; reservado lanza `HorarioReservadoException`; inexistente o ya dado de baja lanza no encontrado
- [x] T048 [P] [US4] Prueba de integración en `backend/src/test/java/ar/edu/ipm/ulicut/integration/HorarioExcepcionalBajaIT.java`: `DELETE` 204/404/409; el horario eliminado desaparece de la disponibilidad y del listado; al cancelar el turno reservado (por el cliente y por el administrador) el horario vuelve a `LIBRE` y reaparece (FR-013), y entonces puede eliminarse; el historial del cliente conserva el turno cancelado
- [x] T049 [P] [US4] Prueba de componente de la acción "Eliminar" con confirmación y deshabilitada si el estado es `RESERVADO` en `frontend/tests/AccionEliminarHorarioExcepcional.test.tsx`

### Implementation for User Story 4

- [x] T050 [US4] Agregar `eliminar` (baja lógica) a `backend/src/main/java/ar/edu/ipm/ulicut/service/HorarioExcepcionalService.java`: bloqueo `PESSIMISTIC_WRITE`, rechazo si tiene turno reservado y marca de `data-model.md` `HorarioExcepcional.activo` en `false` (depende de T043)
- [x] T051 [US4] Agregar `DELETE /api/horarios-excepcionales/{id}` (204) a `backend/src/main/java/ar/edu/ipm/ulicut/controller/HorarioExcepcionalController.java` (depende de T050, T044)
- [x] T052 [US4] Agregar `eliminarHorarioExcepcional` a `frontend/src/services/horariosExcepcionalesService.ts`, la acción `eliminar` a `frontend/src/hooks/useHorariosExcepcionales.ts` y el botón "Eliminar" con confirmación en `frontend/src/components/TablaHorariosExcepcionales.tsx` (depende de T046)

**Checkpoint**: las cuatro historias funcionan por separado.

---

## Phase 7: Polish & Cross-Cutting Concerns

- [x] T053 [P] Prueba de seguridad por rol de todos los endpoints del recurso (administrador, peluquero, cliente, sin sesión) en `backend/src/test/java/ar/edu/ipm/ulicut/integration/HorarioExcepcionalSeguridadIT.java`
- [ ] T054 [P] Agregar registros de log (alta, modificación y baja con id y administrador) en `backend/src/main/java/ar/edu/ipm/ulicut/service/HorarioExcepcionalService.java`, sin datos sensibles
- [ ] T055 [P] Verificar que respuestas, códigos de estado y códigos de error implementados coinciden con `specs/003-abm-turnos-disponibles/contracts/horarios-excepcionales.openapi.yaml`, ajustando código o contrato según corresponda
- [ ] T056 [P] Prueba de la ruta `/admin/horarios-excepcionales` para usuarios no administradores (redirige o muestra acceso denegado) en `frontend/tests/AdminHorariosExcepcionalesAcceso.test.tsx`
- [ ] T057 Ejecutar toda la suite (`cd backend && ./mvnw verify` y `cd frontend && npm test`) y corregir fallas
- [ ] T058 Ejecutar la validación manual de `specs/003-abm-turnos-disponibles/quickstart.md` (pasos 1 a 8) y registrar discrepancias

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: T001 y T002 primero (bloquean T003); T003 y T004 en paralelo.
- **Foundational (Phase 2)**: depende de Setup y bloquea todas las historias. Orden interno: T005 → T007 → T008 → T009; T006, T010, T011, T012, T014, T015 en paralelo; T013 tras T011.
- **User Stories (Phase 3+)**: dependen de Foundational. Por las dependencias de archivos compartidos (`HorarioExcepcionalService`, `HorarioExcepcionalController`, página y hook del frontend) se recomienda el orden US1 → US2 → US3 → US4.
- **Polish (Phase 7)**: depende de las historias deseadas.

### User Story Dependencies

- **US1 (P1)**: tras Foundational; sin otras historias.
- **US2 (P2)**: tras Foundational; extiende los archivos creados en US1 (T035 usa T022, T036 usa T023).
- **US3 (P3)**: tras Foundational; extiende servicio, controlador y frontend de US1/US2 (T043, T044, T046).
- **US4 (P3)**: tras Foundational; extiende los de US3 (T050, T051, T052). La prueba de cancelación (T048) usa la reserva de US1.

### Within Each User Story

- Pruebas primero y verificar que fallan; luego repositorio → servicio → controlador → frontend.

## Parallel Opportunities

- Setup: T003 y T004.
- Foundational: T006, T007, T010, T011, T012, T014 y T015 (T008, T009 y T013 tras sus dependencias).
- Todas las pruebas de cada historia (marcadas [P]) en paralelo.
- Frontend y backend de una misma historia pueden avanzar en paralelo una vez definidos los DTO y tipos (T010, T015).

### Parallel Example: User Story 1

```bash
# Pruebas de US1 en paralelo:
Task: "T016 HorarioExcepcionalServiceTest (crear)"
Task: "T017 DisponibilidadServiceTest"
Task: "T018 HorarioExcepcionalAltaIT"
Task: "T019 ReservaHorarioExcepcionalIT"
Task: "T020 FormularioHorarioExcepcional.test.tsx"

# Frontend de US1 en paralelo con el backend (tras T010/T015):
Task: "T027 horariosExcepcionalesService.ts + useHorariosExcepcionales.ts"
Task: "T028 FormularioHorarioExcepcional.tsx"
```

---

## Implementation Strategy

### MVP First (solo User Story 1)

1. Phase 1 (T001 a T004) y Phase 2 (T005 a T015).
2. Phase 3: US1 (T016 a T030).
3. **Detenerse y validar**: `quickstart.md` pasos 1 a 3 y reserva por un cliente.
4. Demostrar/desplegar si corresponde.

### Incremental Delivery

1. Fundación + US1 → MVP (el negocio ya puede atender fuera de jornada).
2. + US2 → el administrador ve y filtra lo que creó.
3. + US3 → corrige horarios libres sin eliminarlos.
4. + US4 → retira horarios y completa el ABM.
5. Polish (T053 a T058).
