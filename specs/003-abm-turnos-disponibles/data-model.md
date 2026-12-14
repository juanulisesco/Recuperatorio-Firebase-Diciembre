# Modelo de datos (Fase 1): ABM de Turnos Disponibles

Incremental sobre el modelo de `001-reserva-turnos` (`usuarios`, `turnos`, `servicios`). Nomenclatura
según el Principio II de la constitución (tablas y columnas en snake_case y en español).

## Entidad nueva: `HorarioExcepcional` (tabla `horarios_excepcionales`)

| Columna | Tipo | Reglas |
|---------|------|--------|
| `id` | BIGSERIAL PK | |
| `peluquero_id` | BIGINT NOT NULL | FK a `usuarios(id)`; el usuario debe tener `es_peluquero = true` (validado en servicio) |
| `fecha_hora_inicio` | TIMESTAMP NOT NULL | Segundos = 0; debe ser futura al crear/modificar (servicio) |
| `fecha_hora_fin` | TIMESTAMP NOT NULL | `CHECK (fecha_hora_fin = fecha_hora_inicio + INTERVAL '1 hour')` |
| `activo` | BOOLEAN NOT NULL DEFAULT TRUE | Baja lógica (FR-006) |
| `creado_en` | TIMESTAMP NOT NULL | |
| `actualizado_en` | TIMESTAMP NOT NULL | |

Restricciones e índices:

- `EXCLUDE USING gist (peluquero_id WITH =, tsrange(fecha_hora_inicio, fecha_hora_fin) WITH &&) WHERE (activo)`
  evita solapamiento entre horarios excepcionales activos del mismo peluquero (requiere
  `CREATE EXTENSION btree_gist`).
- Índice `idx_horarios_excepcionales_peluquero_inicio (peluquero_id, fecha_hora_inicio)`.

Estado derivado (no se persiste):

- **LIBRE**: activo y sin turno reservado asociado.
- **RESERVADO**: existe un `turnos` con `estado = 'RESERVADO'` y `horario_excepcional_id = id`.

## Cambios a `turnos` (de `001`)

| Cambio | Detalle |
|--------|---------|
| Nueva columna `horario_excepcional_id` | BIGINT NULL, FK a `horarios_excepcionales(id)`; nula para turnos de horario habitual |
| Índice único parcial | `uq_turnos_horario_excepcional_reservado` sobre `turnos(horario_excepcional_id)` `WHERE estado = 'RESERVADO' AND horario_excepcional_id IS NOT NULL` |
| Regla de `001` FR-024 | La comprobación de "cliente sin dos turnos simultáneos" pasa a comparar intervalos `[inicio, inicio + 1 h)` en vez de la hora de inicio exacta, porque ahora hay inicios en minutos arbitrarios |

El `Turno` conserva su propio `fecha_hora_inicio` y `precio`: modificar o dar de baja el horario no
altera el historial.

## Relaciones

```mermaid
erDiagram
    USUARIOS ||--o{ HORARIOS_EXCEPCIONALES : "peluquero"
    HORARIOS_EXCEPCIONALES ||--o{ TURNOS : "origina (0..n historial, max 1 reservado)"
    USUARIOS ||--o{ TURNOS : "cliente / peluquero"
    SERVICIOS ||--o{ TURNOS : "servicio"
```

## Transiciones de estado

```mermaid
stateDiagram-v2
    [*] --> LIBRE: alta (admin)
    LIBRE --> RESERVADO: reserva de cliente o admin
    RESERVADO --> LIBRE: cancelación del turno (FR-013)
    LIBRE --> LIBRE: modificación (admin)
    LIBRE --> BAJA: baja lógica (admin)
```

`RESERVADO` no admite modificación ni baja (FR-007). `BAJA` es `activo = false` y es terminal.

## Reglas de validación (resumen)

| Regla | Origen | Dónde se aplica |
|-------|--------|-----------------|
| Solo rol `ADMIN` | FR-010 | Seguridad de método y de endpoint |
| Peluquero existente y con `es_peluquero` | FR-001 | `HorarioExcepcionalService` |
| Inicio futuro | FR-009 | `HorarioExcepcionalService` (con `Clock`) |
| Sin solapamiento con jornada habitual (lunes a sábado, 10:00–12:00 y 14:00–19:00) | FR-008 | `DisponibilidadService` |
| Sin solapamiento con otros excepcionales activos del peluquero | FR-008 | Servicio + restricción `EXCLUDE` |
| Modificar/baja solo si LIBRE | FR-005 a FR-007 | Servicio con bloqueo `PESSIMISTIC_WRITE` |
| Liberación al cancelar | FR-013 | Derivada del estado del `Turno` |

## Migración

`V3__horarios_excepcionales.sql` crea la extensión `btree_gist`, la tabla, restricciones e índices,
la columna `horario_excepcional_id` y el índice único parcial en `turnos`. Debe acompañarse de la
actualización de `docs/modelo-datos.md` (Principio VII).
