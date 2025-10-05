-- Test data for TollPlazaRepositoryTest
-- This will be automatically executed by Spring Boot during tests

-- Insert test toll plazas (matching actual table structure)
INSERT INTO toll_plazas (name, location, highway, created_at, updated_at) VALUES 
('Mumbai Test Plaza', 'Mumbai-Pune Highway', 'NH-4', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('Pune Test Plaza', 'Pune-Bangalore Highway', 'NH-4', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('Delhi Test Plaza', 'Delhi-Jaipur Highway', 'NH-8', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- Insert test toll rates (matching actual table structure)
INSERT INTO toll_rates (toll_plaza_id, vehicle_type, rate, is_active, created_at, updated_at) VALUES
(4, 'CAR', 50.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(4, 'TRUCK', 100.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(5, 'CAR', 45.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(5, 'TRUCK', 90.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(6, 'CAR', 60.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(6, 'TRUCK', 120.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
