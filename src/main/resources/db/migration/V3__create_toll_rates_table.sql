CREATE TABLE toll_rates (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    toll_plaza_id BIGINT NOT NULL,
    vehicle_type VARCHAR(50) NOT NULL,
    rate DECIMAL(10, 2) NOT NULL,
    description VARCHAR(255),
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    
    CONSTRAINT unique_plaza_vehicle UNIQUE (toll_plaza_id, vehicle_type)
);

-- Create indexes for better performance
CREATE INDEX idx_toll_rates_plaza_id ON toll_rates(toll_plaza_id);
CREATE INDEX idx_toll_rates_vehicle_type ON toll_rates(vehicle_type);
