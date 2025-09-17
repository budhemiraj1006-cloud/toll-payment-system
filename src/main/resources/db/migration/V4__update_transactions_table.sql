-- Add foreign key constraints
ALTER TABLE transactions 
ADD CONSTRAINT fk_transactions_toll_rate 
    FOREIGN KEY (toll_rate_id) REFERENCES toll_rates(id);

ALTER TABLE transactions 
ADD CONSTRAINT fk_transactions_user 
    FOREIGN KEY (user_id) REFERENCES users(id);

ALTER TABLE transactions 
ADD CONSTRAINT fk_transactions_vehicle 
    FOREIGN KEY (vehicle_id) REFERENCES vehicles(id);

-- Add indexes for better performance
CREATE INDEX idx_transactions_toll_rate_id ON transactions(toll_rate_id);
CREATE INDEX idx_transactions_user_id ON transactions(user_id);
CREATE INDEX idx_transactions_status ON transactions(payment_status);

-- V4_update_transactions_table.sql
ALTER TABLE transactions 
ADD COLUMN payment_gateway_transaction_id VARCHAR(255),
ADD COLUMN failure_reason TEXT,
ADD COLUMN user_email VARCHAR(255);