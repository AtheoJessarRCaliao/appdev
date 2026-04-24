package impastay.com.ui.chat;

import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentChange;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.MetadataChanges;
import com.google.firebase.firestore.Query;
import impastay.com.R;
import impastay.com.core.constants.FirestoreContract;
import impastay.com.core.models.Message;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ChatActivity extends AppCompatActivity {

    private static final String TAG = "ChatActivity";
    private RecyclerView rvMessages;
    private EditText etMessage;
    private View btnSend, btnBack;
    private TextView tvChatParticipantName;
    private FirebaseFirestore db;
    private String currentUserId;
    private String conversationId;
    private String otherParticipantName;
    private String otherParticipantId;
    private MessageAdapter adapter;
    private List<Message> messageList = new ArrayList<>();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);

        db = FirebaseFirestore.getInstance();
        currentUserId = FirebaseAuth.getInstance().getUid();
        
        conversationId = getIntent().getStringExtra("conversationId");
        otherParticipantName = getIntent().getStringExtra("participantName");
        otherParticipantId = getIntent().getStringExtra("otherParticipantId");
        
        btnBack = findViewById(R.id.btnBack);
        tvChatParticipantName = findViewById(R.id.tvChatParticipantName);

        if (otherParticipantName != null && !otherParticipantName.isEmpty()) {
            tvChatParticipantName.setText(otherParticipantName);
        } else {
            tvChatParticipantName.setText("Guest Chat");
        }
        
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }

        rvMessages = findViewById(R.id.rvMessages);
        etMessage = findViewById(R.id.etMessage);
        btnSend = findViewById(R.id.btnSend);

        adapter = new MessageAdapter(messageList, currentUserId);
        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        layoutManager.setStackFromEnd(true);
        rvMessages.setLayoutManager(layoutManager);
        rvMessages.setAdapter(adapter);

        btnSend.setOnClickListener(v -> sendMessage());
        
        if (conversationId != null) {
            listenForMessages();
        }
        
        if (otherParticipantId != null) {
            fetchOtherParticipantName(otherParticipantId);
        }
    }

    private void fetchOtherParticipantName(String userId) {
        db.collection(FirestoreContract.COLLECTION_USERS).document(userId).get()
            .addOnSuccessListener(doc -> {
                if (doc.exists()) {
                    String name = doc.getString("name");
                    if (name != null && !name.isEmpty()) {
                        otherParticipantName = name;
                        tvChatParticipantName.setText(otherParticipantName);
                    }
                }
            });
    }

    private void listenForMessages() {
        // Listen with MetadataChanges to handle pending timestamps locally
        db.collection(FirestoreContract.COLLECTION_MESSAGES)
            .whereEqualTo("conversationId", conversationId)
            .addSnapshotListener(MetadataChanges.INCLUDE, (value, error) -> {
                if (error != null) {
                    Log.e(TAG, "Chat Listen Error", error);
                    return;
                }
                if (value != null) {
                    boolean hasChanges = false;
                    for (DocumentChange dc : value.getDocumentChanges()) {
                        Message msg = dc.getDocument().toObject(Message.class);
                        msg.id = dc.getDocument().getId();
                        
                        // Handle pending server timestamp (latency compensation)
                        if (msg.createdAt == null && dc.getDocument().getMetadata().hasPendingWrites()) {
                            msg.createdAt = new Date(); // Use local time until server confirms
                        }

                        if (dc.getType() == DocumentChange.Type.ADDED) {
                            boolean exists = false;
                            for (Message m : messageList) {
                                if (msg.id.equals(m.id)) { exists = true; break; }
                            }
                            if (!exists) {
                                messageList.add(msg);
                                hasChanges = true;
                            }
                        } else if (dc.getType() == DocumentChange.Type.MODIFIED) {
                            for (int i = 0; i < messageList.size(); i++) {
                                if (messageList.get(i).id.equals(msg.id)) {
                                    messageList.set(i, msg);
                                    hasChanges = true;
                                    break;
                                }
                            }
                        }
                    }
                    
                    if (hasChanges) {
                        Collections.sort(messageList, (m1, m2) -> {
                            if (m1.createdAt == null) return 1;
                            if (m2.createdAt == null) return -1;
                            return m1.createdAt.compareTo(m2.createdAt);
                        });
                        adapter.notifyDataSetChanged();
                        rvMessages.scrollToPosition(messageList.size() - 1);
                    }
                }
            });
    }

    private void sendMessage() {
        String text = etMessage.getText().toString().trim();
        if (TextUtils.isEmpty(text) || conversationId == null) return;

        etMessage.setText("");

        Message message = new Message();
        message.senderId = currentUserId;
        message.conversationId = conversationId;
        message.text = text;
        // Using FieldValue.serverTimestamp() for real-time consistency
        // But we handle it locally in the listener for "instant" feel
        
        java.util.Map<String, Object> msgMap = new java.util.HashMap<>();
        msgMap.put("senderId", currentUserId);
        msgMap.put("conversationId", conversationId);
        msgMap.put("text", text);
        msgMap.put("createdAt", FieldValue.serverTimestamp());

        db.collection(FirestoreContract.COLLECTION_MESSAGES).add(msgMap);
        
        db.collection(FirestoreContract.COLLECTION_CONVERSATIONS).document(conversationId)
            .update("lastMessage", text, 
                    "updatedAt", FieldValue.serverTimestamp(), 
                    "lastSenderId", currentUserId);
    }

    private static class MessageAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        private static final int TYPE_SENT = 1;
        private static final int TYPE_RECEIVED = 2;
        private List<Message> messages;
        private String currentUserId;
        private SimpleDateFormat timeFormat = new SimpleDateFormat("hh:mm a", Locale.getDefault());

        MessageAdapter(List<Message> messages, String currentUserId) {
            this.messages = messages;
            this.currentUserId = currentUserId;
        }

        @Override
        public int getItemViewType(int position) {
            Message m = messages.get(position);
            if (m.senderId != null && m.senderId.equals(currentUserId)) {
                return TYPE_SENT;
            } else {
                return TYPE_RECEIVED;
            }
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            if (viewType == TYPE_SENT) {
                View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_message_sent, parent, false);
                return new SentViewHolder(v);
            } else {
                View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_message_received, parent, false);
                return new ReceivedViewHolder(v);
            }
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            Message m = messages.get(position);
            String time = m.createdAt != null ? timeFormat.format(m.createdAt) : timeFormat.format(new Date());
            
            if (holder instanceof SentViewHolder) {
                ((SentViewHolder) holder).tvMessage.setText(m.text);
                ((SentViewHolder) holder).tvTime.setText(time);
            } else {
                ((ReceivedViewHolder) holder).tvMessage.setText(m.text);
                ((ReceivedViewHolder) holder).tvTime.setText(time);
            }
        }

        @Override
        public int getItemCount() { return messages.size(); }

        class SentViewHolder extends RecyclerView.ViewHolder {
            TextView tvMessage, tvTime;
            SentViewHolder(View v) { super(v); tvMessage = v.findViewById(R.id.tvMessage); tvTime = v.findViewById(R.id.tvTime); }
        }
        class ReceivedViewHolder extends RecyclerView.ViewHolder {
            TextView tvMessage, tvTime;
            ReceivedViewHolder(View v) { super(v); tvMessage = v.findViewById(R.id.tvMessage); tvTime = v.findViewById(R.id.tvTime); }
        }
    }
}
