# Modelo de datos

Fuente de verdad: las migraciones versionadas en `backend/src/main/resources/db/migration`
(Flyway). Detalle de diseño y reglas de validación en
[specs/001-reserva-turnos/data-model.md](../specs/001-reserva-turnos/data-model.md). Todo cambio de
esquema requiere una migración nueva y la actualización de este documento (Principio VII).

## Migraciones

| Versión | Archivo | Contenido |
|---------|---------|-----------|
| V1 | `V1__usuarios_y_servicios.sql` | Tablas `usuarios` y `servicios`; catálogo inicial de servicios |
| V2 | `V2__turnos_y_sesiones.sql` | Tablas `turnos` y `tokens_revocados` |
| V3 | `V3__horarios_excepcionales.sql` | Tabla `horarios_excepcionales`; turnos ligados a un horario excepcional; solapamiento del cliente por intervalo |

Las migraciones son solo hacia adelante y deben ser compatibles hacia atrás (agregar, no eliminar ni
renombrar en un mismo despliegue), para poder volver a una versión anterior de la aplicación.

La V3 usa la extensión `btree_gist` (trusted desde PostgreSQL 13: la puede crear el dueño de la base sin ser
superusuario).

## Tablas

### `usuarios`

Clientes, peluqueros y la cuenta administradora.

| Columna | Tipo | Reglas |
|---------|------|--------|
| `id` | BIGSERIAL PK | |
| `nombre`, `apellido` | VARCHAR(80) | No vacíos |
| `email` | VARCHAR(254) | En minúsculas; único sin distinguir mayúsculas |
| `contrasenia_hash` | VARCHAR(100) | BCrypt |
| `es_peluquero` | BOOLEAN | Falso para clientes |
| `es_admin` | BOOLEAN | Verdadero solo para el dueño |
| `creado_en`, `actualizado_en` | TIMESTAMP | Hora local del negocio |

Restricciones: `ck_usuarios_un_solo_rol` (no puede ser peluquero y administrador),
`uq_usuarios_email_minuscula`, `uq_usuarios_unico_admin` (una sola cuenta administradora).

### `servicios`

Catálogo fijo: Corte de pelo ($20.000), Barba ($15.000), Corte y Barba ($25.000). `precio > 0`.

### `turnos`

| Columna | Tipo | Reglas |
|---------|------|--------|
| `cliente_id`, `peluquero_id` | BIGINT FK a `usuarios` | |
| `servicio_id` | BIGINT FK a `servicios` | |
| `fecha_hora_inicio` | TIMESTAMP | Duración fija de 1 hora; la jornada se valida en el servicio |
| `precio` | NUMERIC(10,2) | Copia del precio del servicio al reservar |
| `estado` | VARCHAR(10) | `RESERVADO` o `CANCELADO`; no existe "realizado" |
| `version` | BIGINT | Control optimista |

Índices únicos parciales sobre turnos `RESERVADO`: `uq_turnos_peluquero_inicio_reservado` (sin doble
reserva del peluquero) y `uq_turnos_horario_excepcional_reservado` (un turno reservado por horario
excepcional). `ex_turnos_cliente_sin_solapamiento` (V3, restricción de exclusión sobre el intervalo
`fecha_hora_inicio`-`fecha_hora_fin`) impide turnos simultáneos del cliente aunque comiencen en minutos
distintos; `fecha_hora_fin` es una columna generada (inicio + 1 hora).
Los turnos cancelados no cuentan, por lo que su horario vuelve a quedar libre. `horario_excepcional_id`
es nulo en los turnos de la jornada habitual.

### `horarios_excepcionales`

Horarios de 1 hora fuera de la jornada habitual, cargados por el administrador para un peluquero.

| Columna | Tipo | Reglas |
|---------|------|--------|
| `peluquero_id` | BIGINT FK a `usuarios` | Usuario con `es_peluquero` (validado en servicio) |
| `fecha_hora_inicio` | TIMESTAMP | Segundos en 0; futura al crear o modificar (servicio) |
| `fecha_hora_fin` | TIMESTAMP | `CHECK`: exactamente inicio + 1 hora |
| `activo` | BOOLEAN | Baja lógica; los dados de baja se conservan por los turnos cancelados que los referencian |

`ex_horarios_excepcionales_sin_solapamiento`: un peluquero no puede tener dos horarios activos que se
solapen. El solapamiento con la jornada habitual se valida en el servicio (`JornadaHabitual`). El estado
(`LIBRE`/`RESERVADO`) no se guarda: se deriva del turno reservado asociado.

### `tokens_revocados`

`jti` (PK) y `expira_en`: tokens de sesión cerrados antes de vencer; se purgan periódicamente.

## Estados del turno

`RESERVADO` → `CANCELADO` (terminal). "Pasado" o "futuro" se calcula comparando `fecha_hora_inicio`
con la hora actual.
