package com.example.unit_owner.core.models;

public class Notification extends BaseModel {
    public String receiverId;
    public String title;
    public String body;
    public String type; // "BOOKING_REQUEST", "MESSAGE_RECEIVED", "PAYMENT_REMINDER"
    public String relatedId; // ID of the booking/message/etc.
    public boolean isRead;

    public Notification() {
        // Required for Firestore
    }
}
