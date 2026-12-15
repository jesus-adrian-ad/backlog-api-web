ALTER TABLE reunion_punto ADD COLUMN traspasado_a_id BIGINT REFERENCES reunion (id) ON DELETE SET NULL;
