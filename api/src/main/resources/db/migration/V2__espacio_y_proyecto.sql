CREATE TABLE espacio (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre         VARCHAR(60) NOT NULL,
    color          VARCHAR(7)  NOT NULL,
    orden          INTEGER     NOT NULL,
    archivado      BOOLEAN     NOT NULL DEFAULT FALSE,
    creado_en      TIMESTAMPTZ NOT NULL DEFAULT now(),
    actualizado_en TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX ux_espacio_nombre_activo ON espacio (lower(nombre)) WHERE NOT archivado;

CREATE TABLE proyecto (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    espacio_id     BIGINT       NOT NULL REFERENCES espacio (id),
    nombre         VARCHAR(100) NOT NULL,
    descripcion    VARCHAR(500),
    archivado      BOOLEAN      NOT NULL DEFAULT FALSE,
    creado_en      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    actualizado_en TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX ix_proyecto_espacio ON proyecto (espacio_id);
CREATE UNIQUE INDEX ux_proyecto_nombre_activo ON proyecto (espacio_id, lower(nombre)) WHERE NOT archivado;

INSERT INTO espacio (nombre, color, orden) VALUES ('Trabajo', '#1B4965', 1), ('Freelance', '#2EC486', 2);
