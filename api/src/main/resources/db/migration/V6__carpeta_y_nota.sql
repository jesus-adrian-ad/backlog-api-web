CREATE TABLE carpeta (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    padre_id       BIGINT REFERENCES carpeta (id) ON DELETE CASCADE,
    nombre         VARCHAR(100) NOT NULL,
    creado_en      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    actualizado_en TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CHECK (padre_id IS NULL OR padre_id <> id)
);

CREATE UNIQUE INDEX ux_carpeta_nombre ON carpeta (coalesce(padre_id, 0), lower(nombre));

CREATE TABLE nota (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    carpeta_id     BIGINT REFERENCES carpeta (id) ON DELETE CASCADE,
    titulo         VARCHAR(200) NOT NULL,
    contenido      TEXT         NOT NULL DEFAULT '',
    fijada         BOOLEAN      NOT NULL DEFAULT FALSE,
    proyecto_id    BIGINT REFERENCES proyecto (id) ON DELETE SET NULL,
    item_id        BIGINT REFERENCES item (id) ON DELETE SET NULL,
    creado_en      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    actualizado_en TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CHECK (proyecto_id IS NULL OR item_id IS NULL)
);

CREATE INDEX ix_nota_carpeta ON nota (carpeta_id);
CREATE INDEX ix_nota_item ON nota (item_id) WHERE item_id IS NOT NULL;
CREATE INDEX ix_nota_proyecto ON nota (proyecto_id) WHERE proyecto_id IS NOT NULL;
