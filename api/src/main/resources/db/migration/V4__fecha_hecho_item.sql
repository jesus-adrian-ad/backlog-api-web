ALTER TABLE item ADD COLUMN hecho_en TIMESTAMPTZ;

UPDATE item i
SET hecho_en = coalesce(
        (SELECT max(c.creado_en)
         FROM comentario c
         WHERE c.item_id = i.id
           AND c.tipo = 'CAMBIO_ESTADO'
           AND c.estado_nuevo = 'HECHO'),
        i.actualizado_en)
WHERE i.estado = 'HECHO';

ALTER TABLE item
    ADD CONSTRAINT ck_item_hecho_en CHECK ((estado = 'HECHO') = (hecho_en IS NOT NULL));

CREATE INDEX ix_item_hecho_en ON item (hecho_en DESC) WHERE estado = 'HECHO' AND NOT archivado;
