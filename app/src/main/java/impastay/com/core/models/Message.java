package impastay.com.core.models;

import com.google.firebase.firestore.PropertyName;
import java.util.Date;

public class Message extends BaseModel {
    public String senderId;
    public String conversationId;
    public String ownerId;
    public String text;
    public String type;
    public String attachmentUrl;
    
    // Additional fields found in Firestore documents
    public String messageId;
    public Date timestamp;

    public Message() {}

    // Ensure compatibility with different field names
    @PropertyName("messageId")
    public String getMessageId() { return messageId != null ? messageId : id; }
    
    @PropertyName("messageId")
    public void setMessageId(String messageId) { this.messageId = messageId; if (this.id == null) this.id = messageId; }

    @PropertyName("timestamp")
    public Date getTimestamp() { return timestamp != null ? timestamp : createdAt; }

    @PropertyName("timestamp")
    public void setTimestamp(Date timestamp) { this.timestamp = timestamp; if (this.createdAt == null) this.createdAt = timestamp; }
}
