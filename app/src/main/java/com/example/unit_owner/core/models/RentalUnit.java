package com.example.unit_owner.core.models;

import java.util.List;
import java.util.Map;

public class RentalUnit extends BaseModel {
    public String ownerId;
    public String title;
    public String description;
    public double basePrice;
    public String address;
    public List<String> images;
    public String status; // "AVAILABLE", "MAINTENANCE", "OCCUPIED"
    public Map<String, Object> amenities; // e.g., {"wifi": true, "parking": false}

    public RentalUnit() {
        // Required for Firestore
    }
}
