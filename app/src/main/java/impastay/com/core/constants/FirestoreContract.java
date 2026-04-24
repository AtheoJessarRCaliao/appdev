package impastay.com.core.constants;

public class FirestoreContract {
    public static final String COLLECTION_USERS = "users";
    public static final String COLLECTION_OWNERS = "owners";
    public static final String COLLECTION_UNITS = "units";
    
    // Multi-collection Booking Architecture
    public static final String COLLECTION_BOOKINGS = "bookings"; // Master Upcoming
    public static final String COLLECTION_BOOKINGS_APPROVAL = "bookings_for_approval";
    public static final String COLLECTION_BOOKINGS_TO_PAY = "bookings_to_pay";
    public static final String COLLECTION_BOOKINGS_BOOKED = "bookings_booked";
    public static final String COLLECTION_BOOKINGS_HISTORY = "bookings_history";
    
    public static final String COLLECTION_INVOICES = "invoices";

    public static final String COLLECTION_CONVERSATIONS = "conversations";
    public static final String COLLECTION_MESSAGES = "messages";
    public static final String COLLECTION_SUBSCRIPTIONS = "subscriptions";
    public static final String COLLECTION_REPORTS = "reports";
    public static final String COLLECTION_SYSTEM_CONFIGS = "system_configs";
    public static final String COLLECTION_UPDATE_LOGS = "update_logs";

    public static final String ROLE_ADMIN = "ADMIN";
    public static final String ROLE_OWNER = "OWNER";
    public static final String ROLE_TENANT = "TENANT";

    public static final String STATUS_UNIT_AVAILABLE = "AVAILABLE";
    public static final String STATUS_UNIT_MAINTENANCE = "MAINTENANCE";
    public static final String STATUS_UNIT_OCCUPIED = "OCCUPIED";

    public static final String STATUS_BOOKING_PENDING = "PENDING";
    public static final String STATUS_BOOKING_APPROVED = "APPROVED";
    public static final String STATUS_BOOKING_REJECTED = "REJECTED";
    public static final String STATUS_BOOKING_CONFIRMED = "CONFIRMED";
    public static final String STATUS_BOOKING_CHECKED_IN = "CHECKED_IN";
    public static final String STATUS_BOOKING_CHECKED_OUT = "CHECKED_OUT";
    public static final String STATUS_BOOKING_COMPLETED = "COMPLETED";
    public static final String STATUS_BOOKING_CANCELLED = "CANCELLED";

    public static final String FIELD_ID = "id";
    public static final String FIELD_OWNER_ID = "ownerId";
    public static final String FIELD_CREATED_AT = "createdAt";
    public static final String FIELD_UPDATED_AT = "updatedAt";
    public static final String FIELD_STATUS = "status";
}
