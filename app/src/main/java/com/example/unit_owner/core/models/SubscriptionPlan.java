package com.example.unit_owner.core.models;

import java.util.List;

public class SubscriptionPlan extends BaseModel {
    public String name;
    public double price;
    public int maxUnits;
    public List<String> features;
    public boolean isActive;

    public SubscriptionPlan() {
        // Required for Firestore
    }
}
