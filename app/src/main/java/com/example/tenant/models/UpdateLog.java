package com.example.tenant.models;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.ServerTimestamp;

public class UpdateLog {
    private int versionCode;
    private String versionName;
    private String releaseNotes;
    private boolean isForceUpdate;
    private String apkUrl;
    private String platform; // ADMIN, OWNER, TENANT

    @ServerTimestamp
    private Timestamp releaseDate;

    public UpdateLog() {}

    // Getters and Setters
    public int getVersionCode() { return versionCode; }
    public void setVersionCode(int versionCode) { this.versionCode = versionCode; }
    public String getVersionName() { return versionName; }
    public void setVersionName(String versionName) { this.versionName = versionName; }
    public String getReleaseNotes() { return releaseNotes; }
    public void setReleaseNotes(String releaseNotes) { this.releaseNotes = releaseNotes; }
    public boolean isForceUpdate() { return isForceUpdate; }
    public void setForceUpdate(boolean forceUpdate) { isForceUpdate = forceUpdate; }
    public String getApkUrl() { return apkUrl; }
    public void setApkUrl(String apkUrl) { this.apkUrl = apkUrl; }
    public String getPlatform() { return platform; }
    public void setPlatform(String platform) { this.platform = platform; }
    public Timestamp getReleaseDate() { return releaseDate; }
    public void setReleaseDate(Timestamp releaseDate) { this.releaseDate = releaseDate; }
}
