package impastay.com.core.models;

import com.google.firebase.firestore.PropertyName;
import com.google.firebase.firestore.ServerTimestamp;
import java.util.Date;

public class Invoice extends BaseModel {
    public String bookingId;
    public String tenantId;
    public String ownerId;
    
    // Mapping multiple possible field names for amount
    @PropertyName("amount")
    public double amount;
    @PropertyName("totalAmount")
    public double totalAmount;
    @PropertyName("price")
    public double price;

    // Mapping multiple possible field names for status
    @PropertyName("status")
    public String status;
    @PropertyName("paymentStatus")
    public String paymentStatus;
    @PropertyName("invoiceStatus")
    public String invoiceStatus;

    // Display fields often duplicated in invoice collection for record keeping
    @PropertyName("tenantName")
    public String tenantName;
    @PropertyName("guestName")
    public String guestName;
    @PropertyName("unitTitle")
    public String unitTitle;
    
    public String paymentMethod;
    public String referenceNumber;
    public String transactionId;
    
    @ServerTimestamp public Date dueDate;
    @ServerTimestamp public Date paidAt;
    
    public Invoice() {}

    public String getResolvedGuestName() {
        if (tenantName != null && !tenantName.isEmpty()) return tenantName;
        if (guestName != null && !guestName.isEmpty()) return guestName;
        return null; // Return null so we can fallback to Booking object if needed
    }

    public String getResolvedUnitTitle() {
        return (unitTitle != null && !unitTitle.isEmpty()) ? unitTitle : null;
    }

    public double getResolvedAmount() {
        if (amount > 0) return amount;
        if (totalAmount > 0) return totalAmount;
        return price;
    }

    public String getResolvedStatus() {
        if (status != null && !status.isEmpty()) return status;
        if (paymentStatus != null && !paymentStatus.isEmpty()) return paymentStatus;
        if (invoiceStatus != null && !invoiceStatus.isEmpty()) return invoiceStatus;
        return "UNPAID";
    }
}
