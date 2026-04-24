package com.example.unit_owner.core.models;

public class User extends BaseModel {
    public String name;
    public String email;
    public String role; // "ADMIN", "OWNER", "TENANT"
    public String ownerId; // For Tenants: ID of the Owner they belong to. For Owners: their own UID.
    public String phoneNumber;
    public String profileImageUrl;
    public String fcmToken;
    public boolean isActive;

    public User() {
        // Required for Firestore
    }
}
