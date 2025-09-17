-- Insert default permissions
INSERT INTO permissions (name, description) VALUES
('MANAGE_USERS', 'Can create, update, and delete users'),
('MANAGE_ROLES', 'Can create, update, and delete roles'),
('MANAGE_TOLL_PLAZAS', 'Can create, update, and delete toll plazas'),
('PROCESS_TRANSACTIONS', 'Can process toll transactions'),
('VIEW_REPORTS', 'Can view system reports'),
('MANAGE_VEHICLES', 'Can manage vehicle information'),
('UPDATE_TOLL_RATES', 'Can update toll rates');

-- Insert default roles
INSERT INTO roles (name, description) VALUES
('ADMIN', 'System administrator with full access'),
('TOLL_OPERATOR', 'Toll plaza operator'),
('USER', 'Regular system user');

-- Assign permissions to ADMIN role
INSERT INTO role_permissions (role_id, permission_id) 
SELECT r.id, p.id FROM roles r, permissions p WHERE r.name = 'ADMIN';

-- Assign specific permissions to TOLL_OPERATOR
INSERT INTO role_permissions (role_id, permission_id) 
SELECT r.id, p.id FROM roles r, permissions p 
WHERE r.name = 'TOLL_OPERATOR' 
AND p.name IN ('PROCESS_TRANSACTIONS', 'VIEW_REPORTS', 'MANAGE_VEHICLES');

-- Assign basic permissions to USER
INSERT INTO role_permissions (role_id, permission_id) 
SELECT r.id, p.id FROM roles r, permissions p 
WHERE r.name = 'USER' 
AND p.name = 'VIEW_REPORTS';