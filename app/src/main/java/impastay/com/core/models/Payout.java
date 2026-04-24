package impastay.com.core.models;

import java.util.Date;

public class Payout extends BaseModel {
    public String ownerId;
    public double amount;
    public String status; // "PENDING", "PROCESSING", "COMPLETED", "FAILED"
    public String paymentMethod;
    public String referenceNumber;
    public Date processedAt;

    public Payout() {}
}
