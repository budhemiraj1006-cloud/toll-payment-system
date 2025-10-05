-- Create test failed transactions with payment gateway IDs for testing refund functionality

-- Insert a failed transaction with gateway payment ID (simulating Razorpay payment that failed but money was debited)
INSERT INTO transactions (
    amount, customer_email, customer_phone, failure_reason,
    gateway_payment_id, payment_gateway, payment_gateway_transaction_id,
    payment_method, payment_status, transaction_time, transaction_type,
    toll_plaza_id, user_id, vehicle_id, transaction_reference
) VALUES (
    45.00, 'user@test.com', '+919876543210', 'System timeout after debit',
    'pay_razorpay_12345', 'razorpay', 'txn_gateway_67890',
    'UPI', 'FAILED', NOW(), 'TOLL_PAYMENT',
    1, 2, 1, 'TXN_FAILED_001'
);

-- Insert another failed transaction with different gateway
INSERT INTO transactions (
    amount, customer_email, customer_phone, failure_reason,
    gateway_payment_id, payment_gateway, payment_gateway_transaction_id,
    payment_method, payment_status, transaction_time, transaction_type,
    toll_plaza_id, user_id, vehicle_id, transaction_reference
) VALUES (
    75.50, 'user2@test.com', '+919876543211', 'Network error after payment initiated',
    'pay_stripe_56789', 'stripe', 'pi_stripe_abcdef',
    'Credit Card', 'FAILED', NOW(), 'TOLL_PAYMENT',
    2, 3, 2, 'TXN_FAILED_002'
);

-- Insert a failed transaction without gateway ID (should NOT show refund button)
INSERT INTO transactions (
    amount, customer_email, customer_phone, failure_reason,
    payment_method, payment_status, transaction_time, transaction_type,
    toll_plaza_id, user_id, vehicle_id, transaction_reference
) VALUES (
    30.00, 'user3@test.com', '+919876543212', 'User cancelled payment',
    'UPI', 'FAILED', NOW(), 'TOLL_PAYMENT',
    3, 4, 3, 'TXN_FAILED_003'
);