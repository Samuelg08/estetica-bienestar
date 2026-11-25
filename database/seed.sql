USE bienestar_en_casa;

SET @clave_demo := '$2a$10$oOWy6UOImAPmnNdOEZEVHOFLSXpG3tCCvq3mYFY3x75Qdpw29/Ope';

INSERT IGNORE INTO zonas_atencion (id, nombre) VALUES
    (UUID(), 'Comuna 17'),
    (UUID(), 'Comuna 19'),
    (UUID(), 'Comuna 2'),
    (UUID(), 'Pance');

INSERT IGNORE INTO usuarios (id, correo_electronico, contrasena, nombres, apellidos, telefono, rol, version_sesion) VALUES
    ('00000000-0000-4000-8000-000000000001', 'laura.gomez@demo.com', @clave_demo, 'Laura', 'Gómez', '3001112233', 'P', 0),
    ('00000000-0000-4000-8000-000000000002', 'carlos.ruiz@demo.com', @clave_demo, 'Carlos', 'Ruiz', '3104445566', 'P', 0),
    ('00000000-0000-4000-8000-000000000003', 'ana.torres@demo.com', @clave_demo, 'Ana', 'Torres', '3001234567', 'C', 0),
    ('00000000-0000-4000-8000-000000000004', 'juan.perez@demo.com', @clave_demo, 'Juan', 'Pérez', '3157778899', 'C', 0);

INSERT IGNORE INTO proveedores (usuario_id, nombre_completo, titulo_profesional, anios_experiencia, telefono) VALUES
    ('00000000-0000-4000-8000-000000000001', 'Laura Gómez', 'Masajista terapéutica', 6, '3001112233'),
    ('00000000-0000-4000-8000-000000000002', 'Carlos Ruiz', 'Cosmetólogo', 4, '3104445566');

INSERT IGNORE INTO clientes (usuario_id, nombre_completo, telefono, direccion_atencion, barrio_comuna) VALUES
    ('00000000-0000-4000-8000-000000000003', 'Ana Torres', '3001234567', 'Calle 5 # 38-20', 'Comuna 19'),
    ('00000000-0000-4000-8000-000000000004', 'Juan Pérez', '3157778899', 'Carrera 100 # 16-30', 'Comuna 17');

INSERT IGNORE INTO perfiles_proveedor (proveedor_id, descripcion_profesional, especialidades) VALUES
    ('00000000-0000-4000-8000-000000000001', 'Masajes relajantes y descontracturantes a domicilio con aceites esenciales.', 'Masaje sueco, piedras calientes'),
    ('00000000-0000-4000-8000-000000000002', 'Cuidado facial y limpieza profunda con productos hipoalergénicos.', 'Limpieza facial, hidratación');

INSERT IGNORE INTO proveedor_zonas_atencion (proveedor_id, zona_id)
SELECT '00000000-0000-4000-8000-000000000001', id FROM zonas_atencion WHERE nombre IN ('Comuna 17', 'Comuna 19', 'Pance');

INSERT IGNORE INTO proveedor_zonas_atencion (proveedor_id, zona_id)
SELECT '00000000-0000-4000-8000-000000000002', id FROM zonas_atencion WHERE nombre IN ('Comuna 2', 'Comuna 19');

INSERT IGNORE INTO disponibilidad (id, dia_semana, hora_inicio, hora_fin, fecha_inicio, fecha_fin, tipo, proveedores_usuario_id) VALUES
    ('00000000-0000-4000-8100-000000000001', 'L', '08:00:00', '18:00:00', NULL, NULL, 'D', '00000000-0000-4000-8000-000000000001'),
    ('00000000-0000-4000-8100-000000000002', 'M', '08:00:00', '18:00:00', NULL, NULL, 'D', '00000000-0000-4000-8000-000000000001'),
    ('00000000-0000-4000-8100-000000000003', 'W', '08:00:00', '18:00:00', NULL, NULL, 'D', '00000000-0000-4000-8000-000000000001'),
    ('00000000-0000-4000-8100-000000000004', 'J', '08:00:00', '18:00:00', NULL, NULL, 'D', '00000000-0000-4000-8000-000000000001'),
    ('00000000-0000-4000-8100-000000000005', 'V', '08:00:00', '18:00:00', NULL, NULL, 'D', '00000000-0000-4000-8000-000000000001'),
    ('00000000-0000-4000-8100-000000000006', 'S', '09:00:00', '14:00:00', NULL, NULL, 'D', '00000000-0000-4000-8000-000000000001'),
    ('00000000-0000-4000-8100-000000000007', 'D', '09:00:00', '14:00:00', NULL, NULL, 'D', '00000000-0000-4000-8000-000000000001'),
    ('00000000-0000-4000-8100-000000000008', 'L', '10:00:00', '19:00:00', NULL, NULL, 'D', '00000000-0000-4000-8000-000000000002'),
    ('00000000-0000-4000-8100-000000000009', 'W', '10:00:00', '19:00:00', NULL, NULL, 'D', '00000000-0000-4000-8000-000000000002'),
    ('00000000-0000-4000-8100-000000000010', 'V', '10:00:00', '19:00:00', NULL, NULL, 'D', '00000000-0000-4000-8000-000000000002');

INSERT IGNORE INTO servicios (id, nombre, categoria, descripcion, duracion_minutos, precio, estado, proveedores_usuario_id) VALUES
    ('00000000-0000-4000-8200-000000000001', 'Masaje relajante', 'Masajes Corporales', 'Masaje de cuerpo completo con aceites tibios para liberar tensión.', 60, 85000, 'ACTIVO', '00000000-0000-4000-8000-000000000001'),
    ('00000000-0000-4000-8200-000000000002', 'Masaje con piedras calientes', 'Masajes Corporales', 'Sesión de relajación profunda con piedras volcánicas calientes.', 90, 120000, 'ACTIVO', '00000000-0000-4000-8000-000000000001'),
    ('00000000-0000-4000-8200-000000000003', 'Limpieza facial profunda', 'Cuidado Facial', 'Limpieza, exfoliación e hidratación para todo tipo de piel.', 60, 70000, 'ACTIVO', '00000000-0000-4000-8000-000000000002'),
    ('00000000-0000-4000-8200-000000000004', 'Reflexología', 'Terapias Holísticas', 'Masaje en puntos reflejos de los pies para relajación general.', 30, 45000, 'INACTIVO', '00000000-0000-4000-8000-000000000001');

INSERT IGNORE INTO insumos (id, nombre, servicio_id) VALUES
    ('00000000-0000-4000-8300-000000000001', 'Aceite de almendras', '00000000-0000-4000-8200-000000000001'),
    ('00000000-0000-4000-8300-000000000002', 'Toallas calientes', '00000000-0000-4000-8200-000000000001'),
    ('00000000-0000-4000-8300-000000000003', 'Piedras volcánicas', '00000000-0000-4000-8200-000000000002'),
    ('00000000-0000-4000-8300-000000000004', 'Gel limpiador suave', '00000000-0000-4000-8200-000000000003'),
    ('00000000-0000-4000-8300-000000000005', 'Mascarilla hidratante', '00000000-0000-4000-8200-000000000003');

INSERT IGNORE INTO multimedia (id, url, tipo, nombre, servicio_id, orden) VALUES
    ('00000000-0000-4000-8400-000000000001', 'https://images.unsplash.com/photo-1544161515-4ab6ce6db874.jpg', 'F', 'Sala de masaje', '00000000-0000-4000-8200-000000000001', 0),
    ('00000000-0000-4000-8400-000000000002', 'https://images.unsplash.com/photo-1600334129128-685c5582fd35.jpg', 'F', 'Piedras calientes', '00000000-0000-4000-8200-000000000002', 0),
    ('00000000-0000-4000-8400-000000000003', 'https://images.unsplash.com/photo-1570172619644-dfd03ed5d881.jpg', 'F', 'Limpieza facial', '00000000-0000-4000-8200-000000000003', 0);

INSERT IGNORE INTO solicitudes_servicio (
    id, cliente_id, proveedor_id, servicio_id, servicio_nombre, servicio_precio, servicio_duracion_minutos,
    fecha_hora_inicio, fecha_hora_fin, direccion_atencion, barrio, informacion_complementaria, observaciones,
    estado, fecha_respuesta, fecha_completada, observaciones_cierre, fecha_creacion, fecha_ultima_actualizacion, version
) VALUES
    ('00000000-0000-4000-8500-000000000001', '00000000-0000-4000-8000-000000000003', '00000000-0000-4000-8000-000000000001',
     '00000000-0000-4000-8200-000000000001', 'Masaje relajante', 85000, 60,
     TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 3 DAY), '10:00:00'), TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 3 DAY), '11:00:00'),
     'Calle 5 # 38-20', 'Comuna 19', 'Torre 2, apto 301', 'Tengo una mascota en casa',
     'Pendiente', NULL, NULL, NULL, NOW(), NOW(), 0),
    ('00000000-0000-4000-8500-000000000002', '00000000-0000-4000-8000-000000000004', '00000000-0000-4000-8000-000000000001',
     '00000000-0000-4000-8200-000000000002', 'Masaje con piedras calientes', 120000, 90,
     TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 5 DAY), '10:00:00'), TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 5 DAY), '11:30:00'),
     'Carrera 100 # 16-30', 'Comuna 17', 'Casa 12, conjunto Los Pinos', NULL,
     'Aceptada', NOW(), NULL, NULL, NOW(), NOW(), 0),
    ('00000000-0000-4000-8500-000000000003', '00000000-0000-4000-8000-000000000003', '00000000-0000-4000-8000-000000000002',
     '00000000-0000-4000-8200-000000000003', 'Limpieza facial profunda', 70000, 60,
     TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 7 DAY), '11:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 7 DAY), '12:00:00'),
     'Calle 5 # 38-20', 'Comuna 19', NULL, 'Piel sensible',
     'Completada', DATE_SUB(NOW(), INTERVAL 9 DAY), DATE_SUB(NOW(), INTERVAL 7 DAY), 'Se recomendó hidratación diaria', DATE_SUB(NOW(), INTERVAL 10 DAY), DATE_SUB(NOW(), INTERVAL 7 DAY), 0);

INSERT IGNORE INTO solicitudes_servicio (
    id, cliente_id, proveedor_id, servicio_id, servicio_nombre, servicio_precio, servicio_duracion_minutos,
    fecha_hora_inicio, fecha_hora_fin, direccion_atencion, barrio, informacion_complementaria, observaciones,
    estado, motivo_cierre, motivo_rechazo, motivo_cancelacion, cancelado_por, fecha_cancelacion,
    fecha_respuesta, fecha_creacion, fecha_ultima_actualizacion, version
) VALUES
    ('00000000-0000-4000-8500-000000000004', '00000000-0000-4000-8000-000000000004', '00000000-0000-4000-8000-000000000001',
     '00000000-0000-4000-8200-000000000001', 'Masaje relajante', 85000, 60,
     TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '10:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '11:00:00'),
     'Carrera 100 # 16-30', 'Comuna 17', NULL, 'Cita ya realizada, lista para marcar como completada',
     'Aceptada', NULL, NULL, NULL, NULL, NULL,
     DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 4 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY), 0),
    ('00000000-0000-4000-8500-000000000005', '00000000-0000-4000-8000-000000000003', '00000000-0000-4000-8000-000000000001',
     '00000000-0000-4000-8200-000000000002', 'Masaje con piedras calientes', 120000, 90,
     TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 8 DAY), '09:00:00'), TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 8 DAY), '10:30:00'),
     'Calle 5 # 38-20', 'Comuna 19', NULL, NULL,
     'Rechazada', 'Ese día estaré fuera de la ciudad', 'Ese día estaré fuera de la ciudad', NULL, NULL, NULL,
     DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY), 0),
    ('00000000-0000-4000-8500-000000000006', '00000000-0000-4000-8000-000000000004', '00000000-0000-4000-8000-000000000002',
     '00000000-0000-4000-8200-000000000003', 'Limpieza facial profunda', 70000, 60,
     TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 6 DAY), '11:00:00'), TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 6 DAY), '12:00:00'),
     'Carrera 100 # 16-30', 'Comuna 17', NULL, NULL,
     'Cancelada', 'Me surgió un viaje de trabajo', NULL, 'Me surgió un viaje de trabajo', 'CLIENTE', DATE_SUB(NOW(), INTERVAL 1 DAY),
     DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY), 0);
