package com.example.tenant.models;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.PropertyName;
import com.google.firebase.firestore.ServerTimestamp;

public class Message {
    private String messageId;
    private String conversationId;
    private String senderId;
    private String text;
    private String type; // TEXT, IMAGE
    
    @ServerTimestamp
    private Timestamp timestamp;

    public Message() {}

    // Getters and Setters
    @PropertyName("messageId")
    public String getMessageId() { return messageId; }
    @PropertyName("messageId")
    public void setMessageId(String messageId) { this.messageId = messageId; }
    
    @PropertyName("id")
    public String getId() { return messageId; }
    @PropertyName("id")
    public void setId(String id) { this.messageId = id; }

    public String getConversationId() { return conversationId; }
    public void setConversationId(String conversationId) { this.conversationId = conversationId; }
    
    public String getSenderId() { return senderId; }
    public void setSenderId(String senderId) { this.senderId = senderId; }
    
    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
    
    @PropertyName("message")
    public String getMessage() { return text; }
    @PropertyName("message")
    public void setMessage(String message) { this.text = message; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    
    @PropertyName("timestamp")
    public Timestamp getTimestamp() { return timestamp; }
    @PropertyName("timestamp")
    public void setTimestamp(Timestamp timestamp) { this.timestamp = timestamp; }

    @PropertyName("time")
    public Timestamp getTime() { return timestamp; }
    @PropertyName("time")
    public void setTime(Timestamp time) { this.timestamp = time; }

    @PropertyName("createdAt")
    public Timestamp getCreatedAt() { return timestamp; }
    @PropertyName("createdAt")
    public void setCreatedAt(Timestamp createdAt) { this.timestamp = createdAt; }
}
