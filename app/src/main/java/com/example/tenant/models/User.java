package com.example.tenant.models;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.IgnoreExtraProperties;
import com.google.firebase.firestore.PropertyName;
import com.google.firebase.firestore.ServerTimestamp;
import java.util.ArrayList;
import java.util.List;

@IgnoreExtraProperties
public class User {
    private String uid;
    private String email;
    private String fullName;
    private String phoneNumber;
    private String address;
    private String role; 
    private String fcmToken;
    private String profileImageUrl;
    private boolean isActive;
    private List<String> favorites = new ArrayList<>();

    @ServerTimestamp
    private Timestamp createdAt;
    @ServerTimestamp
    private Timestamp updatedAt;

    public User() {}

    public User(String uid, String email, String fullName, String role) {
        this.uid = uid;
        this.email = email;
        this.fullName = fullName;
        this.role = role;
        this.isActive = true;
    }

    // Mapping Firestore 'id' to 'uid'
    @PropertyName("id") public String getId() { return uid; }
    @PropertyName("id") public void setId(String id) { this.uid = id; }
    
    @PropertyName("uid") public String getUid() { return uid; }
    @PropertyName("uid") public void setUid(String uid) { this.uid = uid; }

    // Mapping Firestore 'name' to 'fullName'
    @PropertyName("name") public String getName() { return fullName; }
    @PropertyName("name") public void setName(String name) { this.fullName = name; }
    
    @PropertyName("fullName") public String getFullName() { return fullName; }
    @PropertyName("fullName") public void setFullName(String fullName) { this.fullName = fullName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhoneNumber() { return phoneNumber; }
    public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getFcmToken() { return fcmToken; }
    public void setFcmToken(String fcmToken) { this.fcmToken = fcmToken; }
    public String getProfileImageUrl() { return profileImageUrl; }
    public void setProfileImageUrl(String profileImageUrl) { this.profileImageUrl = profileImageUrl; }
    
    public String getSafeProfileImageUrl() {
        return RentalUnit.sanitizeUrl(profileImageUrl);
    }

    public List<String> getFavorites() { return favorites; }
    public void setFavorites(List<String> favorites) { this.favorites = favorites; }
    
    @PropertyName("isActive") public boolean isActive() { return isActive; }
    @PropertyName("isActive") public void setActive(boolean active) { isActive = active; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }
    public Timestamp getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Timestamp updatedAt) { this.updatedAt = updatedAt; }
}
