USE bienestar_en_casa;

INSERT IGNORE INTO disponibilidad (id, dia_semana, hora_inicio, hora_fin, fecha_inicio, fecha_fin, tipo, proveedores_usuario_id) VALUES
    ('00000000-0000-4000-8600-000000000100', NULL, NULL, NULL, DATE_ADD(CURDATE(), INTERVAL 10 DAY), DATE_ADD(CURDATE(), INTERVAL 10 DAY), 'N', '00000000-0000-4000-8000-000000000001');

INSERT IGNORE INTO solicitudes_servicio (
    id, cliente_id, proveedor_id, servicio_id, servicio_nombre, servicio_precio, servicio_duracion_minutos,
    fecha_hora_inicio, fecha_hora_fin, direccion_atencion, barrio, informacion_complementaria, observaciones,
    estado, motivo_cierre, motivo_cancelacion, cancelado_por, fecha_cancelacion, fecha_respuesta,
    fecha_creacion, fecha_ultima_actualizacion, version
) VALUES
    ('00000000-0000-4000-8600-000000000001', '00000000-0000-4000-8000-000000000003', '00000000-0000-4000-8000-000000000001',
     '00000000-0000-4000-8200-000000000001', 'Masaje relajante', 85000, 60,
     TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 9 DAY), '10:00:00'), TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 9 DAY), '11:00:00'),
     'Calle 5 # 38-20', 'Comuna 19', NULL, 'Prueba 014 E4: solicitud cancelada',
     'Cancelada', 'Tengo un compromiso familiar ese día', 'Tengo un compromiso familiar ese día', 'CLIENTE', DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY),
     DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY), 0),
    ('00000000-0000-4000-8600-000000000002', '00000000-0000-4000-8000-000000000004', '00000000-0000-4000-8000-000000000001',
     '00000000-0000-4000-8200-000000000001', 'Masaje relajante', 85000, 60,
     TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 4 DAY), '10:00:00'), TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 4 DAY), '11:00:00'),
     'Carrera 100 # 16-30', 'Comuna 17', 'Casa 12', 'Prueba 015 E1: aceptar',
     'Pendiente', NULL, NULL, NULL, NULL, NULL, NOW(), NOW(), 0),
    ('00000000-0000-4000-8600-000000000003', '00000000-0000-4000-8000-000000000003', '00000000-0000-4000-8000-000000000001',
     '00000000-0000-4000-8200-000000000001', 'Masaje relajante', 85000, 60,
     TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 10 DAY), '10:00:00'), TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 10 DAY), '11:00:00'),
     'Calle 5 # 38-20', 'Comuna 19', NULL, 'Prueba 015 E2: el proveedor bloqueó ese día después',
     'Pendiente', NULL, NULL, NULL, NULL, NULL, NOW(), NOW(), 0),
    ('00000000-0000-4000-8600-000000000004', '00000000-0000-4000-8000-000000000003', '00000000-0000-4000-8000-000000000001',
     '00000000-0000-4000-8200-000000000001', 'Masaje relajante', 85000, 60,
     TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 5 DAY), '11:00:00'), TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 5 DAY), '12:00:00'),
     'Calle 5 # 38-20', 'Comuna 19', NULL, 'Prueba 015 E3: se cruza con la cita aceptada de Juan',
     'Pendiente', NULL, NULL, NULL, NULL, NULL, NOW(), NOW(), 0),
    ('00000000-0000-4000-8600-000000000005', '00000000-0000-4000-8000-000000000004', '00000000-0000-4000-8000-000000000001',
     '00000000-0000-4000-8200-000000000001', 'Masaje relajante', 85000, 60,
     TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 6 DAY), '10:00:00'), TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 6 DAY), '11:00:00'),
     'Carrera 100 # 16-30', 'Comuna 17', NULL, 'Prueba 015 E4 y E5: rechazar',
     'Pendiente', NULL, NULL, NULL, NULL, NULL, NOW(), NOW(), 0),
    ('00000000-0000-4000-8600-000000000006', '00000000-0000-4000-8000-000000000003', '00000000-0000-4000-8000-000000000001',
     '00000000-0000-4000-8200-000000000001', 'Masaje relajante', 85000, 60,
     TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 7 DAY), '10:00:00'), TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 7 DAY), '11:00:00'),
     'Calle 5 # 38-20', 'Comuna 19', NULL, 'Prueba 015 E6 y E7: proponer otro horario',
     'Pendiente', NULL, NULL, NULL, NULL, NULL, NOW(), NOW(), 0),
    ('00000000-0000-4000-8600-000000000007', '00000000-0000-4000-8000-000000000004', '00000000-0000-4000-8000-000000000001',
     '00000000-0000-4000-8200-000000000001', 'Masaje relajante', 85000, 60,
     TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 11 DAY), '10:00:00'), TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 11 DAY), '11:00:00'),
     'Carrera 100 # 16-30', 'Comuna 17', NULL, 'Prueba 015 E8, E9 y E12',
     'Pendiente', NULL, NULL, NULL, NULL, NULL, NOW(), NOW(), 0),
    ('00000000-0000-4000-8600-000000000008', '00000000-0000-4000-8000-000000000003', '00000000-0000-4000-8000-000000000001',
     '00000000-0000-4000-8200-000000000001', 'Masaje relajante', 85000, 60,
     TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 12 DAY), '10:00:00'), TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 12 DAY), '11:00:00'),
     'Calle 5 # 38-20', 'Comuna 19', NULL, 'Prueba 015 E11: aceptación simultánea (A)',
     'Pendiente', NULL, NULL, NULL, NULL, NULL, NOW(), NOW(), 0),
    ('00000000-0000-4000-8600-000000000009', '00000000-0000-4000-8000-000000000004', '00000000-0000-4000-8000-000000000001',
     '00000000-0000-4000-8200-000000000001', 'Masaje relajante', 85000, 60,
     TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 12 DAY), '10:30:00'), TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 12 DAY), '11:30:00'),
     'Carrera 100 # 16-30', 'Comuna 17', NULL, 'Prueba 015 E11: aceptación simultánea (B)',
     'Pendiente', NULL, NULL, NULL, NULL, NULL, NOW(), NOW(), 0);

INSERT IGNORE INTO solicitudes_servicio (
    id, cliente_id, proveedor_id, servicio_id, servicio_nombre, servicio_precio, servicio_duracion_minutos,
    fecha_hora_inicio, fecha_hora_fin, direccion_atencion, barrio, informacion_complementaria, observaciones,
    estado, fecha_contrapropuesta_inicio, fecha_contrapropuesta_fin, nota_contrapropuesta, fecha_respuesta,
    fecha_creacion, fecha_ultima_actualizacion, version
) VALUES
    ('00000000-0000-4000-8600-000000000010', '00000000-0000-4000-8000-000000000003', '00000000-0000-4000-8000-000000000001',
     '00000000-0000-4000-8200-000000000001', 'Masaje relajante', 85000, 60,
     TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 8 DAY), '10:00:00'), TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 8 DAY), '11:00:00'),
     'Calle 5 # 38-20', 'Comuna 19', NULL, 'Prueba 018 E2: solicitud Sugerida',
     'Sugerida', TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 8 DAY), '12:00:00'), TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 8 DAY), '13:00:00'), 'Te propongo el mediodía', NOW(),
     DATE_SUB(NOW(), INTERVAL 1 DAY), NOW(), 0);
