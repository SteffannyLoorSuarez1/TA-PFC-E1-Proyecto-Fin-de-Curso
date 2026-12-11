-- Datos de publicacion de FORM-TL-03. No se convierten ni completan eventos historicos de E2.
ALTER TABLE eventos
    ADD COLUMN propuesta_id BIGINT CHECK (propuesta_id >= 1),
    ADD COLUMN tipo_evento_id BIGINT REFERENCES tipos_evento(id),
    ADD COLUMN lugar_id BIGINT REFERENCES lugares(id),
    ADD COLUMN responsable_correo VARCHAR(254),
    ADD COLUMN fecha_publicacion TIMESTAMP WITH TIME ZONE,
    ADD COLUMN fecha_actualizacion TIMESTAMP WITH TIME ZONE;
ALTER TABLE eventos ALTER COLUMN aforo DROP NOT NULL;
ALTER TABLE eventos ADD CONSTRAINT eventos_publicados_datos_ck CHECK (
    estado <> 'PUBLICADO' OR (propuesta_id IS NOT NULL AND tipo_evento_id IS NOT NULL
    AND lugar_id IS NOT NULL AND responsable_correo IS NOT NULL AND fecha_publicacion IS NOT NULL
    AND length(trim(descripcion)) BETWEEN 1 AND 500));
