-- Add more toll plazas across India
-- This migration adds 15 toll plazas covering major highways and expressways

INSERT INTO toll_plazas (name, location, highway, description, contact_number, email, is_active, created_at, updated_at) VALUES
('Mumbai-Pune Expressway Plaza', 'Khopoli, Maharashtra', 'Mumbai-Pune Expressway', 'Main toll plaza on Mumbai-Pune expressway with 24/7 operations', '02212345678', 'mumbai-pune@tollplaza.com', true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('Delhi-Gurgaon Plaza', 'Gurgaon, Haryana', 'NH-48', 'Entry point to Gurgaon from Delhi with advanced payment systems', '01112345678', 'delhi-gurgaon@tollplaza.com', true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('Chennai-Bangalore Plaza', 'Krishnagiri, Tamil Nadu', 'NH-44', 'Midway toll plaza on Chennai-Bangalore route', '04412345678', 'chennai-bangalore@tollplaza.com', true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('Kolkata-Durgapur Plaza', 'Durgapur, West Bengal', 'NH-19', 'Major toll plaza on Kolkata-Durgapur highway', '03312345678', 'kolkata-durgapur@tollplaza.com', true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('Hyderabad-Vijayawada Plaza', 'Suryapet, Telangana', 'NH-65', 'Toll plaza connecting Hyderabad to Vijayawada', '04012345678', 'hyderabad-vijayawada@tollplaza.com', true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('Ahmedabad-Vadodara Plaza', 'Nadiad, Gujarat', 'NH-48', 'Expressway toll plaza between Ahmedabad and Vadodara', '07912345678', 'ahmedabad-vadodara@tollplaza.com', true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('Bangalore-Mysore Plaza', 'Ramanagara, Karnataka', 'NH-275', 'Toll plaza on Bangalore-Mysore highway', '08012345678', 'bangalore-mysore@tollplaza.com', true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('Jaipur-Ajmer Plaza', 'Kishangarh, Rajasthan', 'NH-8', 'Toll plaza on Jaipur-Ajmer route', '01411234567', 'jaipur-ajmer@tollplaza.com', true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('Pune-Nashik Plaza', 'Sangamner, Maharashtra', 'NH-50', 'Toll plaza connecting Pune to Nashik', '02012345678', 'pune-nashik@tollplaza.com', true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('Kochi-Thrissur Plaza', 'Angamaly, Kerala', 'NH-544', 'Toll plaza on Kochi-Thrissur highway', '04841234567', 'kochi-thrissur@tollplaza.com', true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('Indore-Bhopal Plaza', 'Dewas, Madhya Pradesh', 'NH-52', 'Toll plaza connecting Indore to Bhopal', '07311234567', 'indore-bhopal@tollplaza.com', true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('Chandigarh-Shimla Plaza', 'Kalka, Haryana', 'NH-5', 'Toll plaza on Chandigarh-Shimla highway', '01721234567', 'chandigarh-shimla@tollplaza.com', true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('Bhubaneswar-Cuttack Plaza', 'Cuttack, Odisha', 'NH-16', 'Toll plaza connecting Bhubaneswar to Cuttack', '06741234567', 'bhubaneswar-cuttack@tollplaza.com', true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('Patna-Gaya Plaza', 'Bodh Gaya, Bihar', 'NH-83', 'Toll plaza on Patna-Gaya route', '06121234567', 'patna-gaya@tollplaza.com', true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('Guwahati-Shillong Plaza', 'Nongpoh, Meghalaya', 'NH-40', 'Toll plaza connecting Guwahati to Shillong', '03611234567', 'guwahati-shillong@tollplaza.com', true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- Add toll rates for each plaza
-- Mumbai-Pune Expressway Plaza (ID: 1)
INSERT INTO toll_rates (toll_plaza_id, vehicle_type, rate, is_active, created_at, updated_at) VALUES
(1, 'Car/Jeep', 75.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(1, 'Bus', 120.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(1, 'Truck', 240.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(1, 'Multi Axle', 390.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- Delhi-Gurgaon Plaza (ID: 2)
INSERT INTO toll_rates (toll_plaza_id, vehicle_type, rate, is_active, created_at, updated_at) VALUES
(2, 'Car/Jeep', 50.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(2, 'Bus', 85.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(2, 'Truck', 170.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(2, 'Multi Axle', 255.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- Chennai-Bangalore Plaza (ID: 3)
INSERT INTO toll_rates (toll_plaza_id, vehicle_type, rate, is_active, created_at, updated_at) VALUES
(3, 'Car/Jeep', 90.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(3, 'Bus', 135.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(3, 'Truck', 270.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(3, 'Multi Axle', 405.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- Kolkata-Durgapur Plaza (ID: 4)
INSERT INTO toll_rates (toll_plaza_id, vehicle_type, rate, is_active, created_at, updated_at) VALUES
(4, 'Car/Jeep', 60.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(4, 'Bus', 100.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(4, 'Truck', 200.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(4, 'Multi Axle', 300.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- Hyderabad-Vijayawada Plaza (ID: 5)
INSERT INTO toll_rates (toll_plaza_id, vehicle_type, rate, is_active, created_at, updated_at) VALUES
(5, 'Car/Jeep', 70.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(5, 'Bus', 110.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(5, 'Truck', 220.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(5, 'Multi Axle', 330.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- Ahmedabad-Vadodara Plaza (ID: 6)
INSERT INTO toll_rates (toll_plaza_id, vehicle_type, rate, is_active, created_at, updated_at) VALUES
(6, 'Car/Jeep', 80.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(6, 'Bus', 130.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(6, 'Truck', 260.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(6, 'Multi Axle', 390.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- Bangalore-Mysore Plaza (ID: 7)
INSERT INTO toll_rates (toll_plaza_id, vehicle_type, rate, is_active, created_at, updated_at) VALUES
(7, 'Car/Jeep', 65.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(7, 'Bus', 105.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(7, 'Truck', 210.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(7, 'Multi Axle', 315.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- Jaipur-Ajmer Plaza (ID: 8)
INSERT INTO toll_rates (toll_plaza_id, vehicle_type, rate, is_active, created_at, updated_at) VALUES
(8, 'Car/Jeep', 55.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(8, 'Bus', 90.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(8, 'Truck', 180.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(8, 'Multi Axle', 270.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- Pune-Nashik Plaza (ID: 9)
INSERT INTO toll_rates (toll_plaza_id, vehicle_type, rate, is_active, created_at, updated_at) VALUES
(9, 'Car/Jeep', 85.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(9, 'Bus', 140.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(9, 'Truck', 280.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(9, 'Multi Axle', 420.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- Kochi-Thrissur Plaza (ID: 10)
INSERT INTO toll_rates (toll_plaza_id, vehicle_type, rate, is_active, created_at, updated_at) VALUES
(10, 'Car/Jeep', 95.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(10, 'Bus', 150.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(10, 'Truck', 300.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(10, 'Multi Axle', 450.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- Indore-Bhopal Plaza (ID: 11)
INSERT INTO toll_rates (toll_plaza_id, vehicle_type, rate, is_active, created_at, updated_at) VALUES
(11, 'Car/Jeep', 45.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(11, 'Bus', 75.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(11, 'Truck', 150.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(11, 'Multi Axle', 225.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- Chandigarh-Shimla Plaza (ID: 12)
INSERT INTO toll_rates (toll_plaza_id, vehicle_type, rate, is_active, created_at, updated_at) VALUES
(12, 'Car/Jeep', 100.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(12, 'Bus', 160.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(12, 'Truck', 320.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(12, 'Multi Axle', 480.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- Bhubaneswar-Cuttack Plaza (ID: 13)
INSERT INTO toll_rates (toll_plaza_id, vehicle_type, rate, is_active, created_at, updated_at) VALUES
(13, 'Car/Jeep', 40.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(13, 'Bus', 65.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(13, 'Truck', 130.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(13, 'Multi Axle', 195.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- Patna-Gaya Plaza (ID: 14)
INSERT INTO toll_rates (toll_plaza_id, vehicle_type, rate, is_active, created_at, updated_at) VALUES
(14, 'Car/Jeep', 35.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(14, 'Bus', 60.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(14, 'Truck', 120.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(14, 'Multi Axle', 180.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- Guwahati-Shillong Plaza (ID: 15)
INSERT INTO toll_rates (toll_plaza_id, vehicle_type, rate, is_active, created_at, updated_at) VALUES
(15, 'Car/Jeep', 110.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(15, 'Bus', 175.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(15, 'Truck', 350.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(15, 'Multi Axle', 525.00, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
