package com.example.unit_owner.core.models;

import java.util.Date;

public class Booking extends BaseModel {
    public String unitId;
    public String tenantId;
    public String ownerId;
    public Date startDate;
    public Date endDate;
    public double totalAmount;
    public String status; // "PENDING", "CONFIRMED", "CHECKED_IN", "COMPLETED", "CANCELLED"
    public String paymentStatus; // "UNPAID", "PARTIAL", "PAID"

    public Booking() {
        // Required for Firestore
    }
}
