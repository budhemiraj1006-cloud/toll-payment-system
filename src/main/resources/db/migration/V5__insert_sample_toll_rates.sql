INSERT INTO toll_plazas (name, location, highway) VALUES 
('Plaza 1', 'Mumbai-Pune Highway KM 25', 'NH-48'),
('Plaza 2', 'Delhi-Agra Highway KM 50', 'NH-2'),
('Plaza 3', 'Bangalore-Chennai Highway KM 30', 'NH-4');

-- Insert sample toll rates for different vehicle types
INSERT INTO toll_rates (toll_plaza_id, vehicle_type, rate, description, is_active) VALUES
-- For Toll Plaza 1
(1, 'CAR', 50.00, 'Standard car toll rate', TRUE),
(1, 'MOTORCYCLE', 25.00, 'Motorcycle toll rate', TRUE),
(1, 'TRUCK', 100.00, 'Heavy truck toll rate', TRUE),
(1, 'BUS', 75.00, 'Bus toll rate', TRUE),
(1, 'VAN', 60.00, 'Van toll rate', TRUE),
-- For Toll Plaza 2
(2, 'CAR', 60.00, 'Standard car toll rate', TRUE),
(2, 'MOTORCYCLE', 30.00, 'Motorcycle toll rate', TRUE),
(2, 'TRUCK', 120.00, 'Heavy truck toll rate', TRUE),
(2, 'BUS', 90.00, 'Bus toll rate', TRUE),
(2, 'VAN', 70.00, 'Van toll rate', TRUE),
-- For Toll Plaza 3
(3, 'CAR', 45.00, 'Standard car toll rate', TRUE),
(3, 'MOTORCYCLE', 20.00, 'Motorcycle toll rate', TRUE),
(3, 'TRUCK', 90.00, 'Heavy truck toll rate', TRUE),
(3, 'BUS', 65.00, 'Bus toll rate', TRUE),
(3, 'VAN', 55.00, 'Van toll rate', TRUE);