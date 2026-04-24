package com.example.unit_owner.core.models;

public class RevenueRecord extends BaseModel {
    public String ownerId;
    public String bookingId;
    public double amount;
    public String type; // "BOOKING_PAYMENT", "SUBSCRIPTION_REFUND", "OTHER"

    public RevenueRecord() {
        // Required for Firestore
    }
}
