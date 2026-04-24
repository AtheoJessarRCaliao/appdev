package impastay.com.core.models;

import java.util.List;

public class Conversation extends BaseModel {
    public List<String> participants; // IDs of owner and tenant
    public String lastMessage;
    public String lastSenderId;
    public String unitId; // Optional: reference to the property
    
    public Conversation() {}
}
