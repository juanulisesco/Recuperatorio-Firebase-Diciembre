# Modelo de datos (Fase 1): Reserva de Turnos

Nomenclatura según el Principio II de la constitución (tablas y columnas en snake_case y en
español). Migraciones: `V1__usuarios_y_servicios.sql` y `V2__turnos_y_sesiones.sql` (la
siguiente, `V3`, la usa `003-abm-turnos-disponibles`).

## `Usuario` (tabla `usuarios`)

Representa clientes, peluqueros y la cuenta administradora.

| Columna | Tipo | Reglas |
|---------|------|--------|
| `id` | BIGSERIAL PK | |
| `nombre` | VARCHAR(80) NOT NULL | No vacío |
| `apellido` | VARCHAR(80) NOT NULL | No vacío |
| `email` | VARCHAR(254) NOT NULL | Formato válido; guardado en minúsculas |
| `contrasenia_hash` | VARCHAR(100) NOT NULL | BCrypt; la contraseña original (mínimo 8 caracteres) no se almacena |
| `es_peluquero` | BOOLEAN NOT NULL DEFAULT FALSE | Falso para clientes, verdadero para peluqueros (FR-002) |
| `es_admin` | BOOLEAN NOT NULL DEFAULT FALSE | Verdadero solo para el dueño (FR-003) |
| `creado_en` | TIMESTAMP NOT NULL | |
| `actualizado_en` | TIMESTAMP NOT NULL | |

Restricciones:

- `uq_usuarios_email_minuscula`: índice único sobre `lower(email)` (FR-014; un email, una cuenta).
- `ck_usuarios_un_solo_rol`: `CHECK (NOT (es_peluquero AND es_admin))`.
- `uq_usuarios_unico_admin`: índice único parcial sobre `es_admin` `WHERE es_admin` (una sola cuenta
  administradora).

Rol derivado: `ADMIN` si `es_admin`; `PELUQUERO` si `es_peluquero`; en otro caso `CLIENTE`.

## `Servicio` (tabla `servicios`)

Catálogo fijo, sembrado por la migración `V1` y de solo lectura en esta versión.

| Columna | Tipo | Reglas |
|---------|------|--------|
| `id` | BIGSERIAL PK | |
| `nombre` | VARCHAR(60) NOT NULL UNIQUE | |
| `precio` | NUMERIC(10,2) NOT NULL | `CHECK (precio > 0)` |

Datos iniciales: Corte de pelo (20000.00), Barba (15000.00), Corte y Barba (25000.00).

## `Turno` (tabla `turnos`)

| Columna | Tipo | Reglas |
|---------|------|--------|
| `id` | BIGSERIAL PK | |
| `cliente_id` | BIGINT NOT NULL | FK a `usuarios(id)`; usuario sin `es_peluquero` ni `es_admin` (validado en servicio) |
| `peluquero_id` | BIGINT NOT NULL | FK a `usuarios(id)`; usuario con `es_peluquero = true` (validado en servicio) |
| `servicio_id` | BIGINT NOT NULL | FK a `servicios(id)` |
| `fecha_hora_inicio` | TIMESTAMP NOT NULL | Hora local del negocio; duración fija de 1 hora; el servicio valida que sea un inicio de la jornada habitual y futuro |
| `precio` | NUMERIC(10,2) NOT NULL | Copia del precio del servicio al reservar (FR-011) |
| `estado` | VARCHAR(10) NOT NULL | `CHECK (estado IN ('RESERVADO','CANCELADO'))`; no existe "realizado" (FR-023) |
| `version` | BIGINT NOT NULL DEFAULT 0 | Control optimista de cancelaciones |
| `creado_en` | TIMESTAMP NOT NULL | |
| `actualizado_en` | TIMESTAMP NOT NULL | |

Restricciones e índices:

- `uq_turnos_peluquero_inicio_reservado`: único `(peluquero_id, fecha_hora_inicio)` `WHERE estado = 'RESERVADO'` (FR-008).
- `uq_turnos_cliente_inicio_reservado`: único `(cliente_id, fecha_hora_inicio)` `WHERE estado = 'RESERVADO'` (FR-024).
- `idx_turnos_cliente_inicio` sobre `(cliente_id, fecha_hora_inicio DESC)` (historial).
- `idx_turnos_peluquero_inicio` sobre `(peluquero_id, fecha_hora_inicio)` (agenda y disponibilidad).

No se agrega un `CHECK` sobre minutos de `fecha_hora_inicio`: `003` admite inicios con minutos
arbitrarios; la regla de la jornada habitual se aplica en el servicio.

## `TokenRevocado` (tabla `tokens_revocados`)

| Columna | Tipo | Reglas |
|---------|------|--------|
| `jti` | VARCHAR(64) PK | Identificador del token revocado al cerrar sesión |
| `expira_en` | TIMESTAMP NOT NULL | Pasada esta fecha la fila se puede purgar; índice `idx_tokens_revocados_expira_en` |

## Relaciones

```mermaid
erDiagram
    USUARIOS ||--o{ TURNOS : "cliente (cliente_id)"
    USUARIOS ||--o{ TURNOS : "peluquero (peluquero_id)"
    SERVICIOS ||--o{ TURNOS : "servicio_id"
```

## Transiciones de estado del turno

```mermaid
stateDiagram-v2
    [*] --> RESERVADO: reserva (cliente o admin)
    RESERVADO --> CANCELADO: cancelación (cliente propio futuro, o admin)
```

`CANCELADO` es terminal. Un turno `RESERVADO` es "pasado" si su `fecha_hora_inicio` es anterior a
la hora actual; se calcula al responder, sin cambiar de estado.

## Reglas de validación (resumen)

| Regla | Origen | Dónde se aplica |
|-------|--------|-----------------|
| Registro público solo crea clientes | FR-001 | `ClienteService` (no acepta flags de rol) |
| Email único sin distinguir mayúsculas | FR-014 | Servicio + índice único |
| Un solo administrador | Assumptions | Índice único parcial + inicializador |
| Solo el admin crea peluqueros | FR-019 | `PeluqueroService` + seguridad `ADMIN` |
| Día lunes a sábado e inicio en la jornada habitual | FR-016 | `DisponibilidadService` / `JornadaHabitual` |
| Inicio futuro | Edge case de la spec | `TurnoService` con `Clock` |
| Sin doble reserva del peluquero | FR-008 | Servicio + índice único parcial |
| Sin dos turnos simultáneos del cliente | FR-024 | Servicio + índice único parcial |
| Precio = precio del servicio | FR-011, FR-017 | `TurnoService` |
| Cancelar: cliente propio y futuro; admin cualquiera `RESERVADO` | FR-015, FR-021 | `TurnoService` |
| Sin modificación de turnos | FR-015, FR-022 | No existe endpoint de edición |
| Acciones por rol | FR-013 | Spring Security, deny-by-default |
