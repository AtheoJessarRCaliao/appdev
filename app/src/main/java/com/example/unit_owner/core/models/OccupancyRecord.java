package com.example.unit_owner.core.models;

import java.util.Date;

public class OccupancyRecord extends BaseModel {
    public String unitId;
    public String ownerId;
    public String tenantId;
    public Date checkInDate;
    public Date checkOutDate;
    public boolean isActive;

    public OccupancyRecord() {
        // Required for Firestore
    }
}
