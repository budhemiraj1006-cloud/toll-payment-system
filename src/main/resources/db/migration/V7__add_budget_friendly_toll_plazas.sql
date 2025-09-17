-- V7__add_budget_friendly_toll_plazas.sql
-- Add additional budget-friendly toll plazas with ultra-low rates

-- Insert additional budget-friendly toll plazas focused on rural and regional connectivity
INSERT INTO toll_plazas (name, location, highway, description, contact_number, email, is_active, rate, created_at, updated_at) VALUES
-- Ultra-budget rural plazas
('Kanpur-Lucknow Budget Plaza', 'Unnao, Uttar Pradesh', 'NH-25', 'Budget-friendly toll plaza for rural connectivity', '05121234567', 'kanpur-lucknow@tollplaza.com', TRUE, 22.00, NOW(), NOW()),
('Nagpur-Raipur Economic Plaza', 'Gondia, Maharashtra', 'NH-53', 'Economic toll plaza for central India transport', '07121234567', 'nagpur-raipur@tollplaza.com', TRUE, 20.00, NOW(), NOW()),
('Coimbatore-Salem Value Plaza', 'Karur, Tamil Nadu', 'NH-544', 'Value-for-money toll plaza in Tamil Nadu', '04221234567', 'coimbatore-salem@tollplaza.com', TRUE, 26.00, NOW(), NOW()),
('Vadodara-Surat Affordable Plaza', 'Bharuch, Gujarat', 'NH-48', 'Affordable toll plaza for Gujarat travelers', '02641234567', 'vadodara-surat@tollplaza.com', TRUE, 24.00, NOW(), NOW()),
('Vijayawada-Visakhapatnam Coast Plaza', 'Rajahmundry, Andhra Pradesh', 'NH-16', 'Coastal highway budget plaza', '08831234567', 'vijayawada-vizag@tollplaza.com', TRUE, 28.00, NOW(), NOW());

-- Add ultra-budget toll rates for the new plazas (Plaza IDs 16-20)
-- Kanpur-Lucknow Budget Plaza (ID: 16) - Ultra-budget rural rates
INSERT INTO toll_rates (toll_plaza_id, vehicle_type, rate, description, is_active, created_at, updated_at) VALUES
(16, 'CAR', 22.00, 'Rural connectivity car rate', TRUE, NOW(), NOW()),
(16, 'MOTORCYCLE', 10.00, 'Ultra-budget motorcycle rate', TRUE, NOW(), NOW()),
(16, 'BUS', 35.00, 'Rural bus service rate', TRUE, NOW(), NOW()),
(16, 'TRUCK', 55.00, 'Small truck rural rate', TRUE, NOW(), NOW()),
(16, 'AUTO_RICKSHAW', 12.00, 'Rural auto-rickshaw rate', TRUE, NOW(), NOW());

-- Nagpur-Raipur Economic Plaza (ID: 17) - Cheapest overall rates
INSERT INTO toll_rates (toll_plaza_id, vehicle_type, rate, description, is_active, created_at, updated_at) VALUES
(17, 'CAR', 20.00, 'Ultra-cheap car rate', TRUE, NOW(), NOW()),
(17, 'MOTORCYCLE', 8.00, 'Cheapest motorcycle rate in system', TRUE, NOW(), NOW()),
(17, 'BUS', 32.00, 'Ultra-budget bus rate', TRUE, NOW(), NOW()),
(17, 'TRUCK', 50.00, 'Cheapest truck rate', TRUE, NOW(), NOW()),
(17, 'AUTO_RICKSHAW', 10.00, 'Ultra-cheap auto rate', TRUE, NOW(), NOW());

-- Coimbatore-Salem Value Plaza (ID: 18) - Tamil Nadu regional rates
INSERT INTO toll_rates (toll_plaza_id, vehicle_type, rate, description, is_active, created_at, updated_at) VALUES
(18, 'CAR', 26.00, 'South India value car rate', TRUE, NOW(), NOW()),
(18, 'MOTORCYCLE', 13.00, 'Value motorcycle rate', TRUE, NOW(), NOW()),
(18, 'BUS', 42.00, 'Regional bus value rate', TRUE, NOW(), NOW()),
(18, 'TRUCK', 68.00, 'Commercial vehicle value rate', TRUE, NOW(), NOW()),
(18, 'AUTO_RICKSHAW', 16.00, 'Auto-rickshaw value rate', TRUE, NOW(), NOW());

-- Vadodara-Surat Affordable Plaza (ID: 19) - Gujarat budget rates  
INSERT INTO toll_rates (toll_plaza_id, vehicle_type, rate, description, is_active, created_at, updated_at) VALUES
(19, 'CAR', 24.00, 'Gujarat affordable car rate', TRUE, NOW(), NOW()),
(19, 'MOTORCYCLE', 11.00, 'Budget Gujarat motorcycle rate', TRUE, NOW(), NOW()),
(19, 'BUS', 38.00, 'Affordable bus service rate', TRUE, NOW(), NOW()),
(19, 'TRUCK', 62.00, 'Budget commercial vehicle rate', TRUE, NOW(), NOW()),
(19, 'AUTO_RICKSHAW', 14.00, 'Affordable auto-rickshaw rate', TRUE, NOW(), NOW());

-- Vijayawada-Visakhapatnam Coast Plaza (ID: 20) - Coastal budget rates
INSERT INTO toll_rates (toll_plaza_id, vehicle_type, rate, description, is_active, created_at, updated_at) VALUES
(20, 'CAR', 28.00, 'Coastal highway car rate', TRUE, NOW(), NOW()),
(20, 'MOTORCYCLE', 15.00, 'Coastal motorcycle rate', TRUE, NOW(), NOW()),
(20, 'BUS', 45.00, 'Coastal bus service rate', TRUE, NOW(), NOW()),
(20, 'TRUCK', 72.00, 'Coastal truck transport rate', TRUE, NOW(), NOW()),
(20, 'AUTO_RICKSHAW', 18.00, 'Coastal auto-rickshaw rate', TRUE, NOW(), NOW());

-- Special Discount Rates for Senior Citizens, Students, and Disabled (for specific plazas)
-- Add special category rates for Plaza 17 (Nagpur-Raipur) - Most affordable plaza
INSERT INTO toll_rates (toll_plaza_id, vehicle_type, rate, description, is_active, created_at, updated_at) VALUES
(17, 'SENIOR_CITIZEN_CAR', 15.00, '25% discount for senior citizens on car toll', TRUE, NOW(), NOW()),
(17, 'STUDENT_MOTORCYCLE', 6.00, '25% discount for students on motorcycle toll', TRUE, NOW(), NOW()),
(17, 'DISABLED_AUTO', 7.50, '25% discount for disabled persons on auto-rickshaw toll', TRUE, NOW(), NOW());

-- Add emergency vehicle free pass rates
INSERT INTO toll_rates (toll_plaza_id, vehicle_type, rate, description, is_active, created_at, updated_at) VALUES
(17, 'AMBULANCE', 0.00, 'Free pass for ambulances and emergency vehicles', TRUE, NOW(), NOW()),
(17, 'FIRE_TRUCK', 0.00, 'Free pass for fire trucks and emergency services', TRUE, NOW(), NOW()),
(17, 'POLICE_VEHICLE', 0.00, 'Free pass for police vehicles on duty', TRUE, NOW(), NOW());

-- Summary of all toll plazas with rates below ₹50:
-- 🏆 TOP 5 CHEAPEST PLAZAS:
-- 1. Plaza 17 (Nagpur-Raipur): CAR ₹20, MOTORCYCLE ₹8, BUS ₹32, AUTO_RICKSHAW ₹10
-- 2. Plaza 16 (Kanpur-Lucknow): CAR ₹22, MOTORCYCLE ₹10, BUS ₹35, AUTO_RICKSHAW ₹12
-- 3. Plaza 19 (Vadodara-Surat): CAR ₹24, MOTORCYCLE ₹11, BUS ₹38, AUTO_RICKSHAW ₹14
-- 4. Plaza 14 (Patna-Gaya): CAR ₹25, MOTORCYCLE ₹12, BUS ₹40, AUTO_RICKSHAW ₹15
-- 5. Plaza 18 (Coimbatore-Salem): CAR ₹26, MOTORCYCLE ₹13, BUS ₹42, AUTO_RICKSHAW ₹16

-- 🚗 ALL VEHICLES UNDER ₹50 PLAZAS:
-- Plaza 11 (Indore-Bhopal): CAR ₹30, MOTORCYCLE ₹15, BUS ₹48, AUTO_RICKSHAW ₹20
-- Plaza 8 (Jaipur-Ajmer): CAR ₹32, MOTORCYCLE ₹16, BUS ₹50, AUTO_RICKSHAW ₹22  
-- Plaza 13 (Bhubaneswar-Cuttack): CAR ₹28, MOTORCYCLE ₹14, BUS ₹45, AUTO_RICKSHAW ₹18
-- Plaza 4 (Kolkata-Durgapur): CAR ₹35, MOTORCYCLE ₹18, AUTO_RICKSHAW ₹25
-- Plaza 2 (Delhi-Gurgaon): CAR ₹40, MOTORCYCLE ₹20, AUTO_RICKSHAW ₹30
-- Plaza 5 (Hyderabad-Vijayawada): CAR ₹42, MOTORCYCLE ₹22, AUTO_RICKSHAW ₹32
-- Plaza 9 (Pune-Nashik): CAR ₹44, MOTORCYCLE ₹24, AUTO_RICKSHAW ₹34
-- Plaza 1 (Mumbai-Pune): CAR ₹45, MOTORCYCLE ₹25, AUTO_RICKSHAW ₹35
-- Plaza 10 (Kochi-Thrissur): CAR ₹46, MOTORCYCLE ₹26, AUTO_RICKSHAW ₹36
-- Plaza 6 (Ahmedabad-Vadodara): CAR ₹48, MOTORCYCLE ₹28, AUTO_RICKSHAW ₹38
