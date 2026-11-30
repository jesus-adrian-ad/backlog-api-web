CREATE TABLE etiqueta (
    id     BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre VARCHAR(40) NOT NULL,
    color  VARCHAR(7)  NOT NULL
);

CREATE UNIQUE INDEX ux_etiqueta_nombre ON etiqueta (lower(nombre));

CREATE TABLE item (
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    proyecto_id       BIGINT       NOT NULL REFERENCES proyecto (id),
    titulo            VARCHAR(200) NOT NULL,
    descripcion       VARCHAR(5000),
    tipo              VARCHAR(20)  NOT NULL CHECK (tipo IN ('FEATURE', 'BUG', 'TAREA', 'DEUDA_TECNICA')),
    estado            VARCHAR(20)  NOT NULL CHECK (estado IN ('BACKLOG', 'EN_PROGRESO', 'BLOQUEADO', 'HECHO')),
    prioridad         VARCHAR(10)  NOT NULL CHECK (prioridad IN ('ALTA', 'MEDIA', 'BAJA')),
    estimacion_horas  NUMERIC(6, 2) CHECK (estimacion_horas >= 0),
    fecha_compromiso  DATE,
    archivado         BOOLEAN      NOT NULL DEFAULT FALSE,
    creado_en         TIMESTAMPTZ  NOT NULL DEFAULT now(),
    actualizado_en    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX ix_item_proyecto_estado ON item (proyecto_id, estado);
CREATE INDEX ix_item_fecha_compromiso ON item (fecha_compromiso) WHERE NOT archivado;

CREATE TABLE item_etiqueta (
    item_id     BIGINT NOT NULL REFERENCES item (id) ON DELETE CASCADE,
    etiqueta_id BIGINT NOT NULL REFERENCES etiqueta (id) ON DELETE CASCADE,
    PRIMARY KEY (item_id, etiqueta_id)
);

CREATE INDEX ix_item_etiqueta_etiqueta ON item_etiqueta (etiqueta_id);

CREATE TABLE checklist_item (
    id      BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    item_id BIGINT       NOT NULL REFERENCES item (id) ON DELETE CASCADE,
    texto   VARCHAR(200) NOT NULL,
    hecho   BOOLEAN      NOT NULL DEFAULT FALSE,
    orden   INTEGER      NOT NULL
);

CREATE INDEX ix_checklist_item_item ON checklist_item (item_id);

CREATE TABLE comentario (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    item_id         BIGINT      NOT NULL REFERENCES item (id) ON DELETE CASCADE,
    tipo            VARCHAR(20) NOT NULL CHECK (tipo IN ('COMENTARIO', 'STOPPER', 'CAMBIO_ESTADO')),
    texto           VARCHAR(2000),
    estado_anterior VARCHAR(20),
    estado_nuevo    VARCHAR(20),
    creado_en       TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (tipo = 'CAMBIO_ESTADO' OR texto IS NOT NULL),
    CHECK (tipo <> 'CAMBIO_ESTADO' OR (estado_anterior IS NOT NULL AND estado_nuevo IS NOT NULL))
);

CREATE INDEX ix_comentario_item ON comentario (item_id, id DESC);
