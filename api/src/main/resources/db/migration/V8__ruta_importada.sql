ALTER TABLE ruta ADD COLUMN slug VARCHAR(80);
CREATE UNIQUE INDEX ux_ruta_slug ON ruta (slug);
