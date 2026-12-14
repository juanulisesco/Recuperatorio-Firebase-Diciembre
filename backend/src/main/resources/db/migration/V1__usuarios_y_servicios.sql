-- Usuarios (clientes, peluqueros y administrador) y catálogo de servicios.
-- Las fechas de auditoría las completa la aplicación con la hora local del negocio.

CREATE TABLE usuarios (
    id                BIGSERIAL    PRIMARY KEY,
    nombre            VARCHAR(80)  NOT NULL,
    apellido          VARCHAR(80)  NOT NULL,
    email             VARCHAR(254) NOT NULL,
    contrasenia_hash  VARCHAR(100) NOT NULL,
    es_peluquero      BOOLEAN      NOT NULL DEFAULT FALSE,
    es_admin          BOOLEAN      NOT NULL DEFAULT FALSE,
    creado_en         TIMESTAMP    NOT NULL,
    actualizado_en    TIMESTAMP    NOT NULL,
    CONSTRAINT ck_usuarios_nombre_no_vacio   CHECK (length(btrim(nombre)) > 0),
    CONSTRAINT ck_usuarios_apellido_no_vacio CHECK (length(btrim(apellido)) > 0),
    CONSTRAINT ck_usuarios_email_minuscula   CHECK (email = lower(email)),
    CONSTRAINT ck_usuarios_un_solo_rol       CHECK (NOT (es_peluquero AND es_admin))
);

-- Un email, una cuenta, sin distinguir mayúsculas.
CREATE UNIQUE INDEX uq_usuarios_email_minuscula ON usuarios (lower(email));

-- Una única cuenta administradora.
CREATE UNIQUE INDEX uq_usuarios_unico_admin ON usuarios (es_admin) WHERE es_admin;

CREATE TABLE servicios (
    id      BIGSERIAL     PRIMARY KEY,
    nombre  VARCHAR(60)   NOT NULL,
    precio  NUMERIC(10,2) NOT NULL,
    CONSTRAINT uq_servicios_nombre          UNIQUE (nombre),
    CONSTRAINT ck_servicios_precio_positivo CHECK (precio > 0)
);

INSERT INTO servicios (nombre, precio) VALUES
    ('Corte de pelo', 20000.00),
    ('Barba',         15000.00),
    ('Corte y Barba', 25000.00);
