package impastay.com.core.models;

public class User extends BaseModel {
    public String name;
    public String email;
    public String role;
    public String ownerId;
    public String phoneNumber;
    public String profileImageUrl;
    public String fcmToken;
    public boolean isActive;

    // Subscription details
    public String subscriptionPlan; // "Basic", "Plus", "Pro"
    public String subscriptionStatus; // "Active", "Pending", "Expired"
    public long subscriptionExpiry;

    // Business Profile details
    public String businessName;
    public String businessAddress;
    public String businessRegistrationNumber;
    public String businessDescription;
    public String taxId;

    public User() {}
}
