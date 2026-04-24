package com.example.unit_owner.core.models;

public class AppSetting extends BaseModel {
    public int minVersionCode;
    public boolean maintenanceMode;
    public String welcomeMessage;
    public String supportEmail;
    public String appType; // "ADMIN", "OWNER", "TENANT"

    public AppSetting() {
        // Required for Firestore
    }
}
