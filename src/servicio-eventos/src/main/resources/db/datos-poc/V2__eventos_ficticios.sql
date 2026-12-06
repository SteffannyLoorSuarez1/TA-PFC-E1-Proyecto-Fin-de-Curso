-- Registros ficticios de la PoC, no son evidencia de eventos reales.
INSERT INTO eventos (id, nombre, descripcion, fecha_inicio, fecha_fin, ubicacion, aforo, estado, dato_prueba)
VALUES
 (101, 'Encuentro de saberes interculturales', 'Dato ficticio para probar el calendario.',
  '2026-12-10T09:00:00-05:00', '2026-12-10T12:00:00-05:00', 'Auditorio de prueba, Quevedo', 120, 'APROBADO', TRUE),
 (102, 'Encuentro de saberes interculturales', 'Dato ficticio para comprobar el desempate por id.',
  '2026-12-10T10:00:00-05:00', '2026-12-10T13:00:00-05:00', 'Aula de prueba, Quevedo', 80, 'APROBADO', TRUE),
 (103, 'Borrador no publicado', 'Dato ficticio que no debe aparecer en las consultas.',
  '2026-12-10T09:00:00-05:00', '2026-12-10T12:00:00-05:00', 'Sala de prueba', 30, 'BORRADOR', TRUE),
 (104, 'Festival de prueba', 'Dato ficticio fuera del intervalo de diciembre.',
  '2027-01-10T09:00:00-05:00', '2027-01-10T12:00:00-05:00', 'Patio de prueba', 150, 'APROBADO', TRUE);

SELECT setval(pg_get_serial_sequence('eventos', 'id'), (SELECT max(id) FROM eventos));
