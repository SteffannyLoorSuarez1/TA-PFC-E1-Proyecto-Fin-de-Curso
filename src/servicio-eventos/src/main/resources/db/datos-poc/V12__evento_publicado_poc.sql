-- Evento publicado ficticio para pruebas locales y demo del perfil poc.
INSERT INTO eventos (
    id, nombre, descripcion, fecha_inicio, fecha_fin, ubicacion, aforo,
    estado, dato_prueba, propuesta_id, tipo_evento_id, lugar_id,
    responsable_correo, fecha_publicacion, fecha_actualizacion
)
VALUES (
    3,
    'Festival de Saberes Ancestrales',
    'Encuentro de saberes, musica y gastronomia de los pueblos del Ecuador.',
    '2026-12-15T09:00:00-05:00',
    '2026-12-15T12:00:00-05:00',
    'Sala de Conferencias',
    120,
    'PUBLICADO',
    TRUE,
    8,
    2,
    4,
    'docente.ejemplo@uteq.edu.ec',
    '2026-12-01T11:00:00-05:00',
    NULL
)
ON CONFLICT (id) DO NOTHING;

SELECT setval(pg_get_serial_sequence('eventos', 'id'), GREATEST((SELECT max(id) FROM eventos), 104));
