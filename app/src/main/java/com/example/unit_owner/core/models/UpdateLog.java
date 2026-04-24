package com.example.unit_owner.core.models;

public class UpdateLog extends BaseModel {
    public String appType; // "ADMIN", "OWNER", "TENANT"
    public int versionCode;
    public String versionName;
    public String updateUrl;
    public String releaseNotes;
    public boolean isPriority;

    public UpdateLog() {
        // Required for Firestore
    }
}
