package com.example.tenant.utils;

public class FirebaseConstants {
    // Collections
    public static final String COL_USERS = "users";
    public static final String COL_UNITS = "units";
    public static final String COL_BOOKINGS = "bookings";
    public static final String COL_BOOKINGS_FOR_APPROVAL = "bookings_for_approval";
    public static final String COL_BOOKINGS_TO_PAY = "bookings_to_pay";
    public static final String COL_BOOKINGS_BOOKED = "bookings_booked";
    public static final String COL_BOOKINGS_HISTORY = "bookings_history";
    public static final String COL_BOOKINGS_CANCELLED = "bookings_cancelled";
    public static final String COL_INVOICES = "invoices";
    public static final String COL_CONVERSATIONS = "conversations";
    public static final String COL_MESSAGES = "messages"; // subcollection
    public static final String COL_NOTIFICATIONS = "notifications";
    public static final String COL_SUBSCRIPTION_PLANS = "subscription_plans";
    public static final String COL_SYSTEM_CONFIGS = "system_configs";
    public static final String COL_REPORTS = "reports";

    // Roles
    public static final String ROLE_ADMIN = "ADMIN";
    public static final String ROLE_OWNER = "OWNER";
    public static final String ROLE_TENANT = "TENANT";

    // Unit Status
    public static final String STATUS_AVAILABLE = "AVAILABLE";
    public static final String STATUS_OCCUPIED = "OCCUPIED";
    public static final String STATUS_MAINTENANCE = "MAINTENANCE";

    // Booking Status (Customer Management Flow)
    public static final String BOOKING_REQUESTED = "REQUESTED";
    public static final String BOOKING_PENDING_PAYMENT = "PENDING_PAYMENT";
    public static final String BOOKING_CONFIRMED = "CONFIRMED";
    public static final String BOOKING_COMPLETED = "COMPLETED";
    public static final String BOOKING_CANCELLED = "CANCELLED";

    // Message Types
    public static final String MSG_TYPE_TEXT = "TEXT";
    public static final String MSG_TYPE_IMAGE = "IMAGE";
}
