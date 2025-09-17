package com.example.toll_plaza_system.entity;

public enum PaymentStatus {
    PENDING,
    COMPLETED,
    FAILED,
    CANCELLED,
    EXPIRED,
    REFUNDED,
    // Legacy statuses for backward compatibility
    SUCCESS,
    FAILURE
}
