ALTER TABLE item
    ADD COLUMN avance_manual INTEGER,
    ADD CONSTRAINT ck_item_avance_manual
        CHECK (avance_manual IS NULL OR (avance_manual BETWEEN 0 AND 100 AND avance_manual % 5 = 0));
