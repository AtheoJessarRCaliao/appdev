package impastay.com.core.models;

import com.google.firebase.firestore.PropertyName;
import java.util.Date;

public class Booking extends BaseModel {
    public String unitId;
    
    @PropertyName("unitTitle")
    public String unitTitle;
    
    public String tenantId;
    
    @PropertyName("tenantName")
    public String tenantName;
    
    @PropertyName("guestName")
    public String guestName;

    public String ownerId;

    @PropertyName("startDate")
    public Date startDate;
    @PropertyName("endDate")
    public Date endDate;

    public Date checkInDate;
    public Date checkOutDate;
    
    @PropertyName("totalAmount")
    public double totalAmount;
    
    @PropertyName("amount")
    public double amount;

    @PropertyName("price")
    public double price;

    @PropertyName("totalPrice")
    public double totalPrice;

    @PropertyName("total_price")
    public double total_price;
    
    public String status;
    public String rejectionReason;
    
    public Date actualCheckInTime;
    public Date actualCheckOutTime;
    
    public String paymentStatus;

    public String note;
    public String cancellationReason;
    public String bookingId;
    public String transactionId;
    public String paymentType;
    public String paymentProof;
    public double amountPaid;
    public double balance;
    public Date paidAt;
    public String paymentMethod;
    public int occupants;

    // New fields to resolve Firestore warnings
    public String bookedCategory;
    public String foreignerCountry;

    // Demographic fields with PropertyName annotations to be 100% sure of mapping
    @PropertyName("femaleGuests")
    public Object femaleGuests;
    
    @PropertyName("maleGuests")
    public Object maleGuests;
    
    @PropertyName("foreignerGuests")
    public Object foreignerGuests;

    // Fallback snake_case mapping via setters
    @PropertyName("female_guests")
    public void setFemaleGuestsSnake(Object val) { if (this.femaleGuests == null) this.femaleGuests = val; }
    
    @PropertyName("male_guests")
    public void setMaleGuestsSnake(Object val) { if (this.maleGuests == null) this.maleGuests = val; }
    
    @PropertyName("foreigner_guests")
    public void setForeignerGuestsSnake(Object val) { if (this.foreignerGuests == null) this.foreignerGuests = val; }

    public Booking() {}

    public int getResolvedFemaleCount() {
        return convertToInt(femaleGuests);
    }

    public int getResolvedMaleCount() {
        return convertToInt(maleGuests);
    }

    public int getResolvedForeignerCount() {
        return convertToInt(foreignerGuests);
    }

    private int convertToInt(Object value) {
        if (value == null) return 0;
        if (value instanceof Number) return ((Number) value).intValue();
        if (value instanceof String) {
            try {
                return (int) Double.parseDouble((String) value);
            } catch (NumberFormatException e) {
                return 0; 
            }
        }
        return 0;
    }

    public String getResolvedGuestName() {
        if (tenantName != null && !tenantName.isEmpty()) return tenantName;
        if (guestName != null && !guestName.isEmpty()) return guestName;
        return "Guest User";
    }

    public double getResolvedAmount() {
        if (totalAmount > 0) return totalAmount;
        if (amount > 0) return amount;
        if (totalPrice > 0) return totalPrice;
        if (total_price > 0) return total_price;
        if (amountPaid > 0) return amountPaid;
        return price;
    }

    public Date getResolvedStartDate() {
        return startDate != null ? startDate : checkInDate;
    }

    public Date getResolvedEndDate() {
        return endDate != null ? endDate : checkOutDate;
    }
}
