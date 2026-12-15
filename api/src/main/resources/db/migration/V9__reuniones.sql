CREATE TABLE reunion (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tipo           VARCHAR(20)  NOT NULL CHECK (tipo IN ('DAILY', 'WEEKLY', 'PUNTUAL', 'UNO_A_UNO')),
    titulo         VARCHAR(200) NOT NULL,
    fecha          DATE         NOT NULL,
    creado_en      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    actualizado_en TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX ix_reunion_fecha ON reunion (fecha DESC, id DESC);
CREATE UNIQUE INDEX ux_reunion_daily_por_dia ON reunion (fecha) WHERE tipo = 'DAILY';

CREATE TABLE reunion_punto (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    reunion_id BIGINT       NOT NULL REFERENCES reunion (id) ON DELETE CASCADE,
    seccion    VARCHAR(60)  NOT NULL,
    orden      INT          NOT NULL,
    texto      VARCHAR(500) NOT NULL,
    hecho      BOOLEAN      NOT NULL DEFAULT FALSE,
    nivel      INTEGER      NOT NULL DEFAULT 0 CHECK (nivel BETWEEN 0 AND 2)
);

CREATE INDEX ix_reunion_punto_reunion ON reunion_punto (reunion_id, seccion, orden);
