-- Horarios excepcionales (fuera de la jornada habitual) cargados por el administrador.
-- Requiere btree_gist para combinar igualdad (peluquero) y solapamiento de rangos en una restricción.
CREATE EXTENSION IF NOT EXISTS btree_gist;

CREATE TABLE horarios_excepcionales (
    id                 BIGSERIAL PRIMARY KEY,
    peluquero_id       BIGINT    NOT NULL,
    fecha_hora_inicio  TIMESTAMP NOT NULL,
    fecha_hora_fin     TIMESTAMP NOT NULL,
    activo             BOOLEAN   NOT NULL DEFAULT TRUE,
    creado_en          TIMESTAMP NOT NULL,
    actualizado_en     TIMESTAMP NOT NULL,
    CONSTRAINT fk_horarios_excepcionales_peluquero FOREIGN KEY (peluquero_id) REFERENCES usuarios (id),
    CONSTRAINT ck_horarios_excepcionales_una_hora  CHECK (fecha_hora_fin = fecha_hora_inicio + INTERVAL '1 hour'),
    CONSTRAINT ck_horarios_excepcionales_minuto    CHECK (date_trunc('minute', fecha_hora_inicio) = fecha_hora_inicio),
    -- Un peluquero no puede tener dos horarios excepcionales activos que se solapen.
    CONSTRAINT ex_horarios_excepcionales_sin_solapamiento
        EXCLUDE USING gist (peluquero_id WITH =, tsrange(fecha_hora_inicio, fecha_hora_fin) WITH &&)
        WHERE (activo)
);

CREATE INDEX idx_horarios_excepcionales_peluquero_inicio
    ON horarios_excepcionales (peluquero_id, fecha_hora_inicio);

-- Un turno puede originarse en un horario excepcional; solo uno reservado por horario.
ALTER TABLE turnos
    ADD COLUMN horario_excepcional_id BIGINT,
    ADD CONSTRAINT fk_turnos_horario_excepcional
        FOREIGN KEY (horario_excepcional_id) REFERENCES horarios_excepcionales (id);

CREATE UNIQUE INDEX uq_turnos_horario_excepcional_reservado
    ON turnos (horario_excepcional_id)
    WHERE estado = 'RESERVADO' AND horario_excepcional_id IS NOT NULL;

-- Con horarios en minutos arbitrarios, "turnos simultáneos del cliente" se evalúa por intervalos.
ALTER TABLE turnos
    ADD COLUMN fecha_hora_fin TIMESTAMP GENERATED ALWAYS AS (fecha_hora_inicio + INTERVAL '1 hour') STORED;

DROP INDEX uq_turnos_cliente_inicio_reservado;

ALTER TABLE turnos
    ADD CONSTRAINT ex_turnos_cliente_sin_solapamiento
        EXCLUDE USING gist (cliente_id WITH =, tsrange(fecha_hora_inicio, fecha_hora_fin) WITH &&)
        WHERE (estado = 'RESERVADO');
