-- V6__add_detailed_toll_rates_below_50.sql
-- Add comprehensive toll rates with focus on affordable rates (below ₹50 for certain vehicle types)

-- Clear existing toll rates if any
DELETE FROM toll_rates;

-- Mumbai-Pune Expressway Plaza (ID: 1) - Premium expressway with some affordable rates
INSERT INTO toll_rates (toll_plaza_id, vehicle_type, rate, description, is_active, created_at, updated_at) VALUES
(1, 'CAR', 45.00, 'Standard rate for cars, sedans, SUVs and small vehicles', TRUE, NOW(), NOW()),
(1, 'MOTORCYCLE', 25.00, 'Budget-friendly rate for motorcycles and scooters', TRUE, NOW(), NOW()),
(1, 'BUS', 75.00, 'Rate for buses, mini-buses and passenger vehicles', TRUE, NOW(), NOW()),
(1, 'TRUCK', 120.00, 'Rate for trucks, lorries and commercial vehicles', TRUE, NOW(), NOW()),
(1, 'AUTO_RICKSHAW', 35.00, 'Affordable rate for auto-rickshaws and three-wheelers', TRUE, NOW(), NOW());

-- Delhi-Gurgaon Plaza (ID: 2) - Urban toll with very affordable motorcycle rates
INSERT INTO toll_rates (toll_plaza_id, vehicle_type, rate, description, is_active, created_at, updated_at) VALUES
(2, 'CAR', 40.00, 'Urban car toll rate', TRUE, NOW(), NOW()),
(2, 'MOTORCYCLE', 20.00, 'Super affordable motorcycle rate', TRUE, NOW(), NOW()),
(2, 'BUS', 65.00, 'Bus toll rate for urban area', TRUE, NOW(), NOW()),
(2, 'TRUCK', 105.00, 'Commercial vehicle rate', TRUE, NOW(), NOW()),
(2, 'AUTO_RICKSHAW', 30.00, 'Three-wheeler affordable rate', TRUE, NOW(), NOW());

-- Chennai-Bangalore Plaza (ID: 3) - Southern highway rates
INSERT INTO toll_rates (toll_plaza_id, vehicle_type, rate, description, is_active, created_at, updated_at) VALUES
(3, 'CAR', 50.00, 'Inter-state highway car rate', TRUE, NOW(), NOW()),
(3, 'MOTORCYCLE', 30.00, 'Motorcycle rate for long-distance travel', TRUE, NOW(), NOW()),
(3, 'BUS', 80.00, 'Long-distance bus rate', TRUE, NOW(), NOW()),
(3, 'TRUCK', 130.00, 'Heavy vehicle commercial rate', TRUE, NOW(), NOW()),
(3, 'AUTO_RICKSHAW', 40.00, 'Auto-rickshaw interstate rate', TRUE, NOW(), NOW());

-- Kolkata-Durgapur Plaza (ID: 4) - Eastern region budget-friendly rates
INSERT INTO toll_rates (toll_plaza_id, vehicle_type, rate, description, is_active, created_at, updated_at) VALUES
(4, 'CAR', 35.00, 'Affordable car rate for eastern region', TRUE, NOW(), NOW()),
(4, 'MOTORCYCLE', 18.00, 'Very budget-friendly motorcycle rate', TRUE, NOW(), NOW()),
(4, 'BUS', 55.00, 'Regional bus affordable rate', TRUE, NOW(), NOW()),
(4, 'TRUCK', 90.00, 'Truck rate for regional transport', TRUE, NOW(), NOW()),
(4, 'AUTO_RICKSHAW', 25.00, 'Lowest auto-rickshaw rate', TRUE, NOW(), NOW());

-- Hyderabad-Vijayawada Plaza (ID: 5) - Telangana state highway
INSERT INTO toll_rates (toll_plaza_id, vehicle_type, rate, description, is_active, created_at, updated_at) VALUES
(5, 'CAR', 42.00, 'State highway car rate', TRUE, NOW(), NOW()),
(5, 'MOTORCYCLE', 22.00, 'Affordable motorcycle rate', TRUE, NOW(), NOW()),
(5, 'BUS', 68.00, 'State transport bus rate', TRUE, NOW(), NOW()),
(5, 'TRUCK', 110.00, 'Commercial truck rate', TRUE, NOW(), NOW()),
(5, 'AUTO_RICKSHAW', 32.00, 'Three-wheeler state rate', TRUE, NOW(), NOW());

-- Ahmedabad-Vadodara Plaza (ID: 6) - Gujarat expressway
INSERT INTO toll_rates (toll_plaza_id, vehicle_type, rate, description, is_active, created_at, updated_at) VALUES
(6, 'CAR', 48.00, 'Gujarat expressway car rate', TRUE, NOW(), NOW()),
(6, 'MOTORCYCLE', 28.00, 'Motorcycle expressway rate', TRUE, NOW(), NOW()),
(6, 'BUS', 78.00, 'Express bus service rate', TRUE, NOW(), NOW()),
(6, 'TRUCK', 125.00, 'Heavy commercial vehicle rate', TRUE, NOW(), NOW()),
(6, 'AUTO_RICKSHAW', 38.00, 'Auto-rickshaw expressway rate', TRUE, NOW(), NOW());

-- Bangalore-Mysore Plaza (ID: 7) - Karnataka state highway
INSERT INTO toll_rates (toll_plaza_id, vehicle_type, rate, description, is_active, created_at, updated_at) VALUES
(7, 'CAR', 38.00, 'State highway affordable car rate', TRUE, NOW(), NOW()),
(7, 'MOTORCYCLE', 19.00, 'Budget motorcycle rate', TRUE, NOW(), NOW()),
(7, 'BUS', 62.00, 'State bus service rate', TRUE, NOW(), NOW()),
(7, 'TRUCK', 100.00, 'Regional truck transport rate', TRUE, NOW(), NOW()),
(7, 'AUTO_RICKSHAW', 28.00, 'Auto-rickshaw regional rate', TRUE, NOW(), NOW());

-- Jaipur-Ajmer Plaza (ID: 8) - Rajasthan regional route (Most affordable rates)
INSERT INTO toll_rates (toll_plaza_id, vehicle_type, rate, description, is_active, created_at, updated_at) VALUES
(8, 'CAR', 32.00, 'Regional route car rate', TRUE, NOW(), NOW()),
(8, 'MOTORCYCLE', 16.00, 'Lowest motorcycle rate', TRUE, NOW(), NOW()),
(8, 'BUS', 50.00, 'Regional bus affordable rate', TRUE, NOW(), NOW()),
(8, 'TRUCK', 82.00, 'Regional truck rate', TRUE, NOW(), NOW()),
(8, 'AUTO_RICKSHAW', 22.00, 'Auto-rickshaw budget rate', TRUE, NOW(), NOW());

-- Pune-Nashik Plaza (ID: 9) - Maharashtra state highway
INSERT INTO toll_rates (toll_plaza_id, vehicle_type, rate, description, is_active, created_at, updated_at) VALUES
(9, 'CAR', 44.00, 'Maharashtra state car rate', TRUE, NOW(), NOW()),
(9, 'MOTORCYCLE', 24.00, 'State motorcycle rate', TRUE, NOW(), NOW()),
(9, 'BUS', 72.00, 'State transport bus rate', TRUE, NOW(), NOW()),
(9, 'TRUCK', 115.00, 'Commercial vehicle state rate', TRUE, NOW(), NOW()),
(9, 'AUTO_RICKSHAW', 34.00, 'Three-wheeler state rate', TRUE, NOW(), NOW());

-- Kochi-Thrissur Plaza (ID: 10) - Kerala coastal highway
INSERT INTO toll_rates (toll_plaza_id, vehicle_type, rate, description, is_active, created_at, updated_at) VALUES
(10, 'CAR', 46.00, 'Coastal highway car rate', TRUE, NOW(), NOW()),
(10, 'MOTORCYCLE', 26.00, 'Motorcycle coastal rate', TRUE, NOW(), NOW()),
(10, 'BUS', 75.00, 'Coastal bus service rate', TRUE, NOW(), NOW()),
(10, 'TRUCK', 120.00, 'Commercial coastal transport rate', TRUE, NOW(), NOW()),
(10, 'AUTO_RICKSHAW', 36.00, 'Auto-rickshaw coastal rate', TRUE, NOW(), NOW());

-- Indore-Bhopal Plaza (ID: 11) - Madhya Pradesh budget-friendly rates (Cheapest overall)
INSERT INTO toll_rates (toll_plaza_id, vehicle_type, rate, description, is_active, created_at, updated_at) VALUES
(11, 'CAR', 30.00, 'Most affordable car rate', TRUE, NOW(), NOW()),
(11, 'MOTORCYCLE', 15.00, 'Cheapest motorcycle rate', TRUE, NOW(), NOW()),
(11, 'BUS', 48.00, 'Budget-friendly bus rate', TRUE, NOW(), NOW()),
(11, 'TRUCK', 75.00, 'Affordable truck rate', TRUE, NOW(), NOW()),
(11, 'AUTO_RICKSHAW', 20.00, 'Cheapest auto-rickshaw rate', TRUE, NOW(), NOW());

-- Chandigarh-Shimla Plaza (ID: 12) - Hill station route
INSERT INTO toll_rates (toll_plaza_id, vehicle_type, rate, description, is_active, created_at, updated_at) VALUES
(12, 'CAR', 55.00, 'Hill station car rate', TRUE, NOW(), NOW()),
(12, 'MOTORCYCLE', 32.00, 'Hill route motorcycle rate', TRUE, NOW(), NOW()),
(12, 'BUS', 85.00, 'Hill station bus rate', TRUE, NOW(), NOW()),
(12, 'TRUCK', 140.00, 'Hill route commercial rate', TRUE, NOW(), NOW()),
(12, 'AUTO_RICKSHAW', 45.00, 'Hill station auto rate', TRUE, NOW(), NOW());

-- Bhubaneswar-Cuttack Plaza (ID: 13) - Odisha regional affordable rates
INSERT INTO toll_rates (toll_plaza_id, vehicle_type, rate, description, is_active, created_at, updated_at) VALUES
(13, 'CAR', 28.00, 'Regional affordable car rate', TRUE, NOW(), NOW()),
(13, 'MOTORCYCLE', 14.00, 'Regional budget motorcycle rate', TRUE, NOW(), NOW()),
(13, 'BUS', 45.00, 'Regional bus service rate', TRUE, NOW(), NOW()),
(13, 'TRUCK', 70.00, 'Regional truck transport rate', TRUE, NOW(), NOW()),
(13, 'AUTO_RICKSHAW', 18.00, 'Regional auto-rickshaw rate', TRUE, NOW(), NOW());

-- Patna-Gaya Plaza (ID: 14) - Bihar budget rates (Second cheapest)
INSERT INTO toll_rates (toll_plaza_id, vehicle_type, rate, description, is_active, created_at, updated_at) VALUES
(14, 'CAR', 25.00, 'Second cheapest car rate', TRUE, NOW(), NOW()),
(14, 'MOTORCYCLE', 12.00, 'Second cheapest motorcycle rate', TRUE, NOW(), NOW()),
(14, 'BUS', 40.00, 'Budget bus service rate', TRUE, NOW(), NOW()),
(14, 'TRUCK', 65.00, 'Affordable commercial rate', TRUE, NOW(), NOW()),
(14, 'AUTO_RICKSHAW', 15.00, 'Second cheapest auto rate', TRUE, NOW(), NOW());

-- Guwahati-Shillong Plaza (ID: 15) - Northeast region rates
INSERT INTO toll_rates (toll_plaza_id, vehicle_type, rate, description, is_active, created_at, updated_at) VALUES
(15, 'CAR', 50.00, 'Northeast region car rate', TRUE, NOW(), NOW()),
(15, 'MOTORCYCLE', 30.00, 'Northeast motorcycle rate', TRUE, NOW(), NOW()),
(15, 'BUS', 80.00, 'Northeast bus service rate', TRUE, NOW(), NOW()),
(15, 'TRUCK', 130.00, 'Northeast commercial rate', TRUE, NOW(), NOW()),
(15, 'AUTO_RICKSHAW', 40.00, 'Northeast auto-rickshaw rate', TRUE, NOW(), NOW());

-- Summary of Plaza with rates below ₹50:
-- Plaza 14 (Patna-Gaya): CAR ₹25, MOTORCYCLE ₹12, BUS ₹40, AUTO_RICKSHAW ₹15
-- Plaza 11 (Indore-Bhopal): CAR ₹30, MOTORCYCLE ₹15, BUS ₹48, AUTO_RICKSHAW ₹20
-- Plaza 8 (Jaipur-Ajmer): CAR ₹32, MOTORCYCLE ₹16, AUTO_RICKSHAW ₹22
-- Plaza 13 (Bhubaneswar-Cuttack): CAR ₹28, MOTORCYCLE ₹14, BUS ₹45, AUTO_RICKSHAW ₹18
-- Plaza 4 (Kolkata-Durgapur): CAR ₹35, MOTORCYCLE ₹18, AUTO_RICKSHAW ₹25
-- Plaza 2 (Delhi-Gurgaon): CAR ₹40, MOTORCYCLE ₹20, AUTO_RICKSHAW ₹30
-- Plaza 5 (Hyderabad-Vijayawada): CAR ₹42, MOTORCYCLE ₹22, AUTO_RICKSHAW ₹32
-- Plaza 9 (Pune-Nashik): CAR ₹44, MOTORCYCLE ₹24, AUTO_RICKSHAW ₹34
-- Plaza 1 (Mumbai-Pune): CAR ₹45, MOTORCYCLE ₹25, AUTO_RICKSHAW ₹35
-- Plaza 10 (Kochi-Thrissur): CAR ₹46, MOTORCYCLE ₹26, AUTO_RICKSHAW ₹36
-- Plaza 6 (Ahmedabad-Vadodara): CAR ₹48, MOTORCYCLE ₹28, AUTO_RICKSHAW ₹38
