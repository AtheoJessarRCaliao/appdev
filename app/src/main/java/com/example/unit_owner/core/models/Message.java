package com.example.unit_owner.core.models;

import java.util.Date;

public class Message extends BaseModel {
    public String senderId;
    public String conversationId;
    public String ownerId;
    public String text;
    public String type; // "TEXT", "IMAGE", "FILE"
    public String attachmentUrl;

    public Message() {
        // Required for Firestore
    }
}
