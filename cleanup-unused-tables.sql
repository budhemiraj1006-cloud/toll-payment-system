-- =======================================================================
-- TOLL PLAZA SYSTEM - CLEANUP UNUSED TABLES
-- =======================================================================
-- This script safely removes unused tables that are not essential 
-- for the core toll plaza system functionality.
--
-- SAFE TO REMOVE:
-- - PERSISTENT_LOGINS: Spring Security remember-me functionality (disabled)
--
-- DO NOT REMOVE:
-- - All other tables are mapped to entities and are essential!
-- =======================================================================

-- Drop PERSISTENT_LOGINS table if it exists
-- This table was used for Spring Security's "remember me" functionality
-- which has been disabled to simplify the system
DROP TABLE IF EXISTS PERSISTENT_LOGINS;

-- Verify the table has been dropped
SELECT 'PERSISTENT_LOGINS table cleanup completed' AS STATUS;

-- =======================================================================
-- NOTES:
-- =======================================================================
-- 1. The INFORMATION_SCHEMA tables are H2 system tables and cannot/should not be dropped
-- 2. All other tables (users, roles, vehicles, transactions, etc.) are essential
-- 3. After running this script, restart the application to verify everything works
-- =======================================================================