package impastay.com.core.models;

import java.util.Date;
import java.util.List;

public class PromoCode extends BaseModel {
    public String ownerId;
    public String code;
    public String discountType; // "PERCENTAGE" or "FIXED"
    public double discountValue;
    public double minBookingAmount;
    public Date startDate;
    public Date endDate;
    public int usageLimit;
    public int currentUsage;
    public boolean isActive;
    public List<String> applicableUnits; // List of unit IDs, empty for all

    public PromoCode() {}
}
