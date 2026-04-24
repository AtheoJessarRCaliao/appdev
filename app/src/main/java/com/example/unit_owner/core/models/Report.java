package com.example.unit_owner.core.models;

import java.util.Map;

public class Report extends BaseModel {
    public String ownerId;
    public String month; // e.g., "2023-10"
    public double totalRevenue;
    public int totalBookings;
    public double occupancyRate;
    public Map<String, Double> revenueByUnit; // unitId -> amount

    public Report() {
        // Required for Firestore
    }
}
