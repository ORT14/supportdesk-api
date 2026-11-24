-- Datos de demostración. Solo se cargan con el perfil "dev".
-- Contraseñas: Admin123! / Agent123! / Customer123!
INSERT INTO users (email, full_name, password_hash, role) VALUES
    ('admin@supportdesk.local', 'Ana Admin', '$2a$10$LflNNvv1dj4yYSRosvPzLerW9nx2uE8IhKgvxJrKMXS5F1WZaaZum', 'ADMIN'),
    ('agent@supportdesk.local', 'Álex Agente', '$2a$10$OUq6wsJs95DVVo0MXhk7UOL6cNrJooc9AECgXU6GZzyeAwY.pxY6q', 'AGENT'),
    ('customer@supportdesk.local', 'Carla Cliente', '$2a$10$kg0D80sTVMVb97JGbq5fQeMP5Qc3JUVcUocSk00A44wj.GoiWKWKK', 'CUSTOMER');

INSERT INTO tickets (title, description, status, priority, requester_id, assignee_id, created_at, updated_at)
SELECT 'No puedo acceder al portal',
       'Al iniciar sesión aparece el error 500 desde esta mañana.',
       'OPEN', 'HIGH', c.id, NULL, now() - INTERVAL '2 hours', now() - INTERVAL '2 hours'
FROM users c WHERE c.email = 'customer@supportdesk.local';

INSERT INTO tickets (title, description, status, priority, requester_id, assignee_id, created_at, updated_at)
SELECT 'Factura con importe incorrecto',
       'La factura de octubre incluye un servicio que no tengo contratado.',
       'IN_PROGRESS', 'MEDIUM', c.id, a.id, now() - INTERVAL '1 day', now() - INTERVAL '3 hours'
FROM users c, users a
WHERE c.email = 'customer@supportdesk.local' AND a.email = 'agent@supportdesk.local';
