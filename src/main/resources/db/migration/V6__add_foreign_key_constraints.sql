-- Add foreign key constraints after all tables exist
ALTER TABLE toll_rates 
ADD CONSTRAINT fk_toll_rates_plaza 
FOREIGN KEY (toll_plaza_id) REFERENCES toll_plazas(id) ON DELETE CASCADE;
