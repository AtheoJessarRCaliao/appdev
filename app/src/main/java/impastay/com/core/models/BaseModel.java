package impastay.com.core.models;

import com.google.firebase.firestore.ServerTimestamp;
import java.util.Date;

public class BaseModel {
    public String id;
    @ServerTimestamp public Date createdAt;
    @ServerTimestamp public Date updatedAt;
    public String createdBy;
    public BaseModel() {}
}
