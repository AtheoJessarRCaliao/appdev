package com.example.tenant.models;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.ServerTimestamp;
import java.util.List;

public class Conversation {
    private String conversationId;
    private List<String> participants;
    private String lastMessage;
    private String lastSenderId;
    private String otherUserName;
    private String otherUserProfileUrl;
    
    @ServerTimestamp
    private Timestamp lastUpdated;

    public Conversation() {}

    // Getters and Setters
    public String getConversationId() { return conversationId; }
    public void setConversationId(String conversationId) { this.conversationId = conversationId; }
    public List<String> getParticipants() { return participants; }
    public void setParticipants(List<String> participants) { this.participants = participants; }
    public String getLastMessage() { return lastMessage; }
    public void setLastMessage(String lastMessage) { this.lastMessage = lastMessage; }
    public String getLastSenderId() { return lastSenderId; }
    public void setLastSenderId(String lastSenderId) { this.lastSenderId = lastSenderId; }
    public String getOtherUserName() { return otherUserName; }
    public void setOtherUserName(String otherUserName) { this.otherUserName = otherUserName; }
    public String getOtherUserProfileUrl() { return otherUserProfileUrl; }
    public void setOtherUserProfileUrl(String otherUserProfileUrl) { this.otherUserProfileUrl = otherUserProfileUrl; }
    public Timestamp getLastUpdated() { return lastUpdated; }
    public void setLastUpdated(Timestamp lastUpdated) { this.lastUpdated = lastUpdated; }
}
