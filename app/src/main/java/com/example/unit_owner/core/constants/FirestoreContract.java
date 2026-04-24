package com.example.unit_owner.core.constants;

public class FirestoreContract {
    // Collections
    public static final String COLLECTION_USERS = "users";
    public static final String COLLECTION_OWNERS = "owners";
    public static final String COLLECTION_UNITS = "units";
    public static final String COLLECTION_BOOKINGS = "bookings";
    public static final String COLLECTION_CONVERSATIONS = "conversations";
    public static final String COLLECTION_MESSAGES = "messages";
    public static final String COLLECTION_SUBSCRIPTIONS = "subscriptions";
    public static final String COLLECTION_REPORTS = "reports";
    public static final String COLLECTION_SYSTEM_CONFIGS = "system_configs";
    public static final String COLLECTION_UPDATE_LOGS = "update_logs";

    // User Roles
    public static final String ROLE_ADMIN = "ADMIN";
    public static final String ROLE_OWNER = "OWNER";
    public static final String ROLE_TENANT = "TENANT";

    // Unit Status
    public static final String STATUS_UNIT_AVAILABLE = "AVAILABLE";
    public static final String STATUS_UNIT_MAINTENANCE = "MAINTENANCE";
    public static final String STATUS_UNIT_OCCUPIED = "OCCUPIED";

    // Booking Status
    public static final String STATUS_BOOKING_PENDING = "PENDING";
    public static final String STATUS_BOOKING_CONFIRMED = "CONFIRMED";
    public static final String STATUS_BOOKING_CHECKED_IN = "CHECKED_IN";
    public static final String STATUS_BOOKING_COMPLETED = "COMPLETED";
    public static final String STATUS_BOOKING_CANCELLED = "CANCELLED";

    // Payment Status
    public static final String PAYMENT_UNPAID = "UNPAID";
    public static final String PAYMENT_PARTIAL = "PARTIAL";
    public static final String PAYMENT_PAID = "PAID";

    // Common Field Names
    public static final String FIELD_ID = "id";
    public static final String FIELD_OWNER_ID = "ownerId";
    public static final String FIELD_CREATED_AT = "createdAt";
    public static final String FIELD_UPDATED_AT = "updatedAt";
    public static final String FIELD_STATUS = "status";
}
