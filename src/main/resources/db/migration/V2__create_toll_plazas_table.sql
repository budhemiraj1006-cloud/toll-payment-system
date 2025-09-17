CREATE TABLE toll_plazas (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    location VARCHAR(200) NOT NULL,
    highway VARCHAR(50),
    administrator_id BIGINT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Create indexes for better performance
CREATE INDEX idx_toll_plazas_name ON toll_plazas(name);
CREATE INDEX idx_toll_plazas_location ON toll_plazas(location);
