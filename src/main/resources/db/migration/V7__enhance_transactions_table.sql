-- V7__enhance_transactions_table.sql
-- Add new columns to transactions table for better transaction history tracking

-- Add new columns if they don't exist
ALTER TABLE transactions 
ADD COLUMN IF NOT EXISTS transaction_status VARCHAR(20) DEFAULT 'PENDING',
ADD COLUMN IF NOT EXISTS payment_method VARCHAR(50),
ADD COLUMN IF NOT EXISTS reference_number VARCHAR(100) UNIQUE,
ADD COLUMN IF NOT EXISTS created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
ADD COLUMN IF NOT EXISTS updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP;

-- Create indexes for better query performance
CREATE INDEX IF NOT EXISTS idx_transactions_user_id ON transactions(user_id);
CREATE INDEX IF NOT EXISTS idx_transactions_toll_plaza_id ON transactions(toll_plaza_id);
CREATE INDEX IF NOT EXISTS idx_transactions_vehicle_id ON transactions(vehicle_id);
CREATE INDEX IF NOT EXISTS idx_transactions_date ON transactions(transaction_date);
CREATE INDEX IF NOT EXISTS idx_transactions_status ON transactions(transaction_status);
CREATE INDEX IF NOT EXISTS idx_transactions_reference_number ON transactions(reference_number);
CREATE INDEX IF NOT EXISTS idx_transactions_amount ON transactions(amount);

-- Create composite indexes for common query patterns
CREATE INDEX IF NOT EXISTS idx_transactions_user_date ON transactions(user_id, transaction_date);
CREATE INDEX IF NOT EXISTS idx_transactions_plaza_date ON transactions(toll_plaza_id, transaction_date);
CREATE INDEX IF NOT EXISTS idx_transactions_user_status ON transactions(user_id, transaction_status);

-- Add constraints
ALTER TABLE transactions 
ADD CONSTRAINT IF NOT EXISTS chk_transaction_status 
CHECK (transaction_status IN ('PENDING', 'COMPLETED', 'FAILED', 'REFUNDED', 'CANCELLED'));

ALTER TABLE transactions 
ADD CONSTRAINT IF NOT EXISTS chk_transaction_amount 
CHECK (amount >= 0);

-- Update existing records with default values if needed
UPDATE transactions 
SET transaction_status = 'COMPLETED' 
WHERE transaction_status IS NULL;

UPDATE transactions 
SET reference_number = CONCAT('TXN_', id, '_', UNIX_TIMESTAMP()) 
WHERE reference_number IS NULL;