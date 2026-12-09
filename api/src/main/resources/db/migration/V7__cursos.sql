CREATE TABLE curso (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    slug           VARCHAR(80)  NOT NULL UNIQUE,
    titulo         VARCHAR(200) NOT NULL,
    version        VARCHAR(30)  NOT NULL,
    descripcion    TEXT         NOT NULL DEFAULT '',
    meta           DATE,
    importado_en   TIMESTAMPTZ  NOT NULL,
    creado_en      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    actualizado_en TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE curso_previo (
    curso_id    BIGINT      NOT NULL REFERENCES curso (id) ON DELETE CASCADE,
    previo_slug VARCHAR(80) NOT NULL,
    PRIMARY KEY (curso_id, previo_slug)
);

CREATE TABLE leccion (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    curso_id       BIGINT       NOT NULL REFERENCES curso (id) ON DELETE CASCADE,
    slug           VARCHAR(80)  NOT NULL,
    orden          INTEGER      NOT NULL,
    titulo         VARCHAR(200) NOT NULL,
    seccion        VARCHAR(120),
    minutos        INTEGER CHECK (minutos IS NULL OR minutos >= 0),
    contenido      TEXT         NOT NULL,
    repaso         TEXT         NOT NULL DEFAULT '',
    completada_en  TIMESTAMPTZ,
    creado_en      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    actualizado_en TIMESTAMPTZ  NOT NULL DEFAULT now(),
    UNIQUE (curso_id, slug)
);

CREATE INDEX ix_leccion_curso_orden ON leccion (curso_id, orden);

CREATE TABLE ruta (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre         VARCHAR(120) NOT NULL,
    descripcion    VARCHAR(500),
    meta           DATE,
    creado_en      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    actualizado_en TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX ux_ruta_nombre ON ruta (lower(nombre));

CREATE TABLE ruta_curso (
    ruta_id  BIGINT NOT NULL REFERENCES ruta (id) ON DELETE CASCADE,
    curso_id BIGINT NOT NULL REFERENCES curso (id) ON DELETE CASCADE,
    PRIMARY KEY (ruta_id, curso_id)
);

ALTER TABLE nota
    ADD COLUMN leccion_id BIGINT REFERENCES leccion (id) ON DELETE SET NULL,
    ADD CONSTRAINT ck_nota_un_vinculo CHECK (leccion_id IS NULL OR (proyecto_id IS NULL AND item_id IS NULL));

CREATE INDEX ix_nota_leccion ON nota (leccion_id) WHERE leccion_id IS NOT NULL;
