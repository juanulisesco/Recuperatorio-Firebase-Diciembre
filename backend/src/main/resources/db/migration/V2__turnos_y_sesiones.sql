-- Turnos y tokens revocados (cierre de sesión).

CREATE TABLE turnos (
    id                 BIGSERIAL     PRIMARY KEY,
    cliente_id         BIGINT        NOT NULL,
    peluquero_id       BIGINT        NOT NULL,
    servicio_id        BIGINT        NOT NULL,
    fecha_hora_inicio  TIMESTAMP     NOT NULL,
    precio             NUMERIC(10,2) NOT NULL,
    estado             VARCHAR(10)   NOT NULL,
    version            BIGINT        NOT NULL DEFAULT 0,
    creado_en          TIMESTAMP     NOT NULL,
    actualizado_en     TIMESTAMP     NOT NULL,
    CONSTRAINT fk_turnos_cliente    FOREIGN KEY (cliente_id)   REFERENCES usuarios (id),
    CONSTRAINT fk_turnos_peluquero  FOREIGN KEY (peluquero_id) REFERENCES usuarios (id),
    CONSTRAINT fk_turnos_servicio   FOREIGN KEY (servicio_id)  REFERENCES servicios (id),
    CONSTRAINT ck_turnos_estado     CHECK (estado IN ('RESERVADO', 'CANCELADO')),
    CONSTRAINT ck_turnos_precio_positivo CHECK (precio > 0)
);

-- Sin doble reserva del peluquero ni dos turnos simultáneos del cliente; los cancelados no cuentan.
CREATE UNIQUE INDEX uq_turnos_peluquero_inicio_reservado
    ON turnos (peluquero_id, fecha_hora_inicio) WHERE estado = 'RESERVADO';
CREATE UNIQUE INDEX uq_turnos_cliente_inicio_reservado
    ON turnos (cliente_id, fecha_hora_inicio) WHERE estado = 'RESERVADO';

CREATE INDEX idx_turnos_cliente_inicio   ON turnos (cliente_id, fecha_hora_inicio DESC);
CREATE INDEX idx_turnos_peluquero_inicio ON turnos (peluquero_id, fecha_hora_inicio);

CREATE TABLE tokens_revocados (
    jti        VARCHAR(64) PRIMARY KEY,
    expira_en  TIMESTAMP   NOT NULL
);

CREATE INDEX idx_tokens_revocados_expira_en ON tokens_revocados (expira_en);
