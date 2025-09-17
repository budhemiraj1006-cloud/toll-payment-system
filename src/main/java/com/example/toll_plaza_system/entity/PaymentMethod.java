package com.example.toll_plaza_system.entity;

/**
 * Enum representing different payment methods available in the system
 */
public enum PaymentMethod {
    // Net Banking
    NET_BANKING("Net Banking", "Internet Banking", PaymentCategory.NET_BANKING),
    
    // UPI Payment Methods (with dummy UPI ID support)
    UPI_GOOGLEPAY("Google Pay", "Google Pay UPI", PaymentCategory.UPI),
    UPI_PHONEPE("PhonePe", "PhonePe UPI", PaymentCategory.UPI),
    UPI_PAYTM("Paytm", "Paytm UPI", PaymentCategory.UPI),
    
    // Digital Wallet
    WALLET_PAY("Wallet Pay", "Digital Wallet Payment", PaymentCategory.WALLET),
    
    // Payment Gateways
    RAZORPAY("Razorpay", "Razorpay Payment Gateway", PaymentCategory.GATEWAY),
    STRIPE("Stripe", "Stripe Payment Gateway", PaymentCategory.GATEWAY),
    PAYPAL("PayPal", "PayPal Payment Gateway", PaymentCategory.GATEWAY);

    private final String displayName;
    private final String description;
    private final PaymentCategory category;

    PaymentMethod(String displayName, String description, PaymentCategory category) {
        this.displayName = displayName;
        this.description = description;
        this.category = category;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }

    public PaymentCategory getCategory() {
        return category;
    }

    /**
     * Check if this payment method is supported in India
     */
    public boolean isSupportedInIndia() {
        // All listed methods are intended for the Indian market except PAYPAL which is global but allowed in UI
        return true;
    }

    /**
     * Check if this is an instant payment method
     */
    public boolean isInstantPayment() {
        return category == PaymentCategory.UPI ||
               category == PaymentCategory.WALLET;
    }

    /**
     * Check if this payment method requires additional verification
     */
    public boolean requiresVerification() {
        return category == PaymentCategory.GATEWAY && (this == STRIPE || this == PAYPAL);
    }

    /**
     * Get payment gateway for this method
     */
    public PaymentGateway getPreferredGateway() {
        // Direct mappings for gateway items
        if (this == RAZORPAY) return PaymentGateway.RAZORPAY;
        if (this == STRIPE) return PaymentGateway.STRIPE;
        if (this == PAYPAL) return PaymentGateway.PAYPAL;
        
        // Category-based defaults
        return switch (category) {
            case UPI, WALLET, NET_BANKING -> PaymentGateway.RAZORPAY;
            case GATEWAY -> PaymentGateway.INTERNAL; // fallback, though gateway items are handled above
        };
    }

    /**
     * Payment categories for grouping
     */
    public enum PaymentCategory {
        UPI("UPI Payments"),
        NET_BANKING("Net Banking"),
        WALLET("Digital Wallets"),
        GATEWAY("Payment Gateways");

        private final String displayName;

        PaymentCategory(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    /**
     * Payment gateway providers
     */
    public enum PaymentGateway {
        RAZORPAY("Razorpay"),
        STRIPE("Stripe"),
        PAYPAL("PayPal"),
        INTERNAL("Internal System");

        private final String displayName;

        PaymentGateway(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }
}
