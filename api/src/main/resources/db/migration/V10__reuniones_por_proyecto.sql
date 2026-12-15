CREATE TABLE reunion_proyecto (
    reunion_id  BIGINT NOT NULL REFERENCES reunion (id) ON DELETE CASCADE,
    orden       INT    NOT NULL,
    proyecto_id BIGINT NOT NULL REFERENCES proyecto (id) ON DELETE CASCADE,
    PRIMARY KEY (reunion_id, orden),
    UNIQUE (reunion_id, proyecto_id)
);

ALTER TABLE reunion_punto ADD COLUMN proyecto_id BIGINT REFERENCES proyecto (id) ON DELETE SET NULL;

UPDATE reunion_punto SET seccion = CASE seccion
    WHEN 'Ayer' THEN 'Logros'
    WHEN 'Hoy' THEN 'Pendientes'
    WHEN 'Asistentes' THEN 'Acuerdos'
    WHEN 'Temas' THEN 'Acuerdos'
    WHEN 'Acciones' THEN 'Pendientes'
    WHEN 'Para la próxima' THEN 'Pendientes'
    ELSE seccion
END;

CREATE INDEX ix_reunion_punto_proyecto ON reunion_punto (reunion_id, proyecto_id, seccion, orden);
