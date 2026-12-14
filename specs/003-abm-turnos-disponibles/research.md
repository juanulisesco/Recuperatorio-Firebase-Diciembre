# Investigación (Fase 0): ABM de Turnos Disponibles

Todas las decisiones respetan `.specify/memory/constitution.md` (Spring Boot, React, PostgreSQL). No
quedan `NEEDS CLARIFICATION` abiertos.

## D1. Modelo del horario excepcional

- **Decisión**: nueva entidad `HorarioExcepcional` (tabla `horarios_excepcionales`) con peluquero,
  `fecha_hora_inicio`, `fecha_hora_fin` (= inicio + 1 h) y `activo` (baja lógica). El estado
  libre/reservado NO se guarda: se deriva de si existe un `Turno` en estado reservado que lo
  referencia (`turnos.horario_excepcional_id`).
- **Justificación**: al derivar el estado, cancelar un turno libera el horario automáticamente
  (FR-013) sin sincronizar dos fuentes de verdad.
- **Alternativas**: (a) reutilizar `Turno` con una bandera "excepcional": mezcla disponibilidad con
  reserva y no permite ofrecer un horario sin cliente; (b) guardar un campo `estado` en el horario:
  riesgo de inconsistencia con el turno.

## D2. Baja lógica

- **Decisión**: la baja (FR-006) marca `activo = false`; no borra la fila.
- **Justificación**: un horario puede tener turnos cancelados asociados (historial del cliente,
  `001` FR-006). Una clave foránea con borrado físico lo impediría. Los pasados también se conservan
  (Assumptions de la spec).
- **Alternativa**: borrado físico con `ON DELETE SET NULL`: pierde la trazabilidad del origen.

## D3. Validación de solapamiento

- **Decisión**: tres reglas, todas con intervalo semiabierto `[inicio, fin)`:
  1. Contra la jornada habitual (lunes a sábado, `[10:00,12:00)` y `[14:00,19:00)`): se calcula en
     `DisponibilidadService` a partir de reglas, no se almacena. Un horario que solo "toca" el borde
     (p. ej. 12:00–13:00) no se solapa y es válido: el descanso 12:00–14:00 está fuera de jornada.
  2. Contra otros horarios excepcionales activos del mismo peluquero: validado en el servicio y
     garantizado en BD con una restricción de exclusión (`EXCLUDE USING gist` sobre
     `peluquero_id` y `tsrange(inicio, fin)` `WHERE activo`, requiere la extensión `btree_gist`).
  3. Hora de inicio pasada: se rechaza si `inicio <= ahora` (con `Clock` inyectado).
- **Justificación**: con minutos arbitrarios (clarificación 3) la igualdad exacta no alcanza; la
  restricción en BD cubre la carrera de dos altas simultáneas. Aplica también a la regla de `001`
  FR-024 (cliente sin dos turnos simultáneos): debe pasar a comparar intervalos, no solo la hora de
  inicio.
- **Alternativas**: solo validación en servicio (no es segura ante concurrencia); bloqueo de tabla
  (excesivo).

## D4. Concurrencia reserva vs. modificación/baja

- **Decisión**: reservar, modificar y dar de baja un horario toman `PESSIMISTIC_WRITE` sobre la fila
  del horario. Un índice único parcial en `turnos(horario_excepcional_id)` para turnos reservados
  impide dos reservas del mismo horario.
- **Justificación**: cumple el edge case "reserva simultánea con baja/modificación" (FR-011) y el
  criterio SC-003.
- **Alternativa**: bloqueo optimista con `@Version`: requiere reintentos en cliente; el volumen es
  bajo y el bloqueo pesimista es más simple.

## D5. Disponibilidad unificada

- **Decisión**: un único `DisponibilidadService.obtenerHorariosDisponibles(peluqueroId, fecha)`
  combina horarios habituales libres y horarios excepcionales activos, libres y futuros. Lo usan el
  flujo del cliente y el alta de turno por el administrador.
- **Justificación**: Principio IV (DRY) de la constitución: la lógica de disponibilidad vive en una
  sola capa de servicio.
- **Reserva**: el endpoint de reserva de `001` sigue recibiendo `peluqueroId + fechaHoraInicio`; el
  servidor resuelve si corresponde a un horario habitual o a uno excepcional activo, así el frontend
  de reserva no cambia su contrato de entrada.

## D6. Zona horaria y precisión

- **Decisión**: hora local del negocio (`America/Argentina/Buenos_Aires`), `LocalDateTime` y
  columnas `timestamp` sin zona. Se exige que segundos y nanosegundos sean 0 (precisión de minuto).
- **Justificación**: negocio local único; evita conversiones. Los precios en pesos de `001` indican
  operación en Argentina.

## D7. API y seguridad

- **Decisión**: recurso `/api/horarios-excepcionales` (plural, español, minúsculas, guion). Spring
  Security con `hasRole('ADMIN')` en todo el recurso; deny-by-default (constitución). Errores `409`
  con código de negocio para conflictos. Autenticación stateless por token tal como pide la
  arquitectura propuesta de la constitución.
- **Alternativa**: anidar bajo `/api/peluqueros/{id}/...`: el ABM es transversal del administrador,
  filtrar por peluquero con parámetro es más simple.

## D8. Versiones y herramientas

- **Decisión**: Java 21 (LTS), Spring Boot 3.x, PostgreSQL 16, React 18 con TypeScript (la
  constitución prevé carpeta `types/`), Vitest + React Testing Library. Migraciones versionadas con
  Flyway (`backend/src/main/resources/db/migration/V3__horarios_excepcionales.sql`).
- **Impacto**: Flyway no figura en la pila de la constitución; el Principio VII exige migraciones
  versionadas, y la sección de pila exige enmienda para tecnologías nuevas. Se registra en
  Complexity Tracking del plan.
- **Alternativa**: scripts SQL manuales numerados: sin control de estado aplicado; descartada.

## D9. Estrategia de pruebas

- **Decisión**: JUnit 5 + Mockito para reglas de `HorarioExcepcionalService` y
  `DisponibilidadService`; pruebas de integración contra PostgreSQL real embebido (zonky, sin Docker) (la
  restricción de exclusión y `btree_gist` no existen en H2); pruebas de seguridad por rol en
  endpoints; Vitest + RTL para la pantalla del administrador.
- **Justificación**: Principio V (NON-NEGOTIABLE).
