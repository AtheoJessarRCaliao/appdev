package com.example.tenant;

import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.tenant.adapters.MessageAdapter;
import com.example.tenant.models.Message;
import com.example.tenant.models.User;
import com.example.tenant.utils.FirebaseConstants;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.SetOptions;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ChatActivity extends AppCompatActivity {

    private static final String TAG = "ChatActivity";
    private RecyclerView rvChat;
    private MessageAdapter messageAdapter;
    private EditText etMessage;
    private FloatingActionButton fabSend;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private String conversationId, ownerId;
    private List<Message> messageList = new ArrayList<>();
    
    private TextView tvRecipientName;
    private ImageView ivRecipientAvatar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        rvChat = findViewById(R.id.rvChat);
        etMessage = findViewById(R.id.etMessage);
        fabSend = findViewById(R.id.fabSend);
        Toolbar toolbar = findViewById(R.id.toolbarChat);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }

        tvRecipientName = findViewById(R.id.tvRecipientName);
        ivRecipientAvatar = findViewById(R.id.ivRecipientAvatar);

        ownerId = getIntent().getStringExtra("OWNER_ID");
        if (ownerId == null) {
            Toast.makeText(this, "Error: Recipient not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        String currentUid = mAuth.getUid();
        if (currentUid == null) {
            Toast.makeText(this, "Please log in again", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Generate deterministic conversation ID
        List<String> ids = new ArrayList<>(Arrays.asList(currentUid, ownerId));
        Collections.sort(ids);
        conversationId = ids.get(0) + "_" + ids.get(1);

        fetchRecipientDetails();
        setupRecyclerView();
        fabSend.setOnClickListener(v -> sendMessage());
        listenForMessages();
    }

    private void fetchRecipientDetails() {
        db.collection(FirebaseConstants.COL_USERS).document(ownerId).get()
                .addOnSuccessListener(doc -> {
                    User user = doc.toObject(User.class);
                    if (user != null) {
                        tvRecipientName.setText(user.getFullName() != null ? user.getFullName() : "Property Owner");
                        String profileUrl = user.getSafeProfileImageUrl();
                        
                        Glide.with(this)
                                .load(profileUrl)
                                .placeholder(R.drawable.impa)
                                .error(R.drawable.impa)
                                .circleCrop()
                                .into(ivRecipientAvatar);
                    }
                });
    }

    private void setupRecyclerView() {
        messageAdapter = new MessageAdapter(messageList);
        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        layoutManager.setStackFromEnd(true);
        rvChat.setLayoutManager(layoutManager);
        rvChat.setAdapter(messageAdapter);
    }

    private CollectionReference getMessagesCollection() {
        // Using top-level collection to sync with Owner side
        return db.collection(FirebaseConstants.COL_MESSAGES);
    }

    private void listenForMessages() {
        // Query the top-level collection filtered by conversationId
        getMessagesCollection()
                .whereEqualTo("conversationId", conversationId)
                .addSnapshotListener((value, error) -> {
                    if (error != null) {
                        Log.e(TAG, "Listen failed: " + error.getMessage(), error);
                        return;
                    }

                    if (value != null) {
                        List<Message> loadedMessages = value.toObjects(Message.class);
                        
                        // Sort locally to handle the 'conversationId' filter without requiring composite indices
                        Collections.sort(loadedMessages, (m1, m2) -> {
                            Timestamp t1 = m1.getTimestamp();
                            Timestamp t2 = m2.getTimestamp();
                            if (t1 == null && t2 == null) return 0;
                            if (t1 == null) return 1;
                            if (t2 == null) return -1;
                            return t1.compareTo(t2);
                        });

                        messageList.clear();
                        messageList.addAll(loadedMessages);
                        messageAdapter.updateList(messageList);
                        
                        if (!messageList.isEmpty()) {
                            rvChat.smoothScrollToPosition(messageList.size() - 1);
                        }
                    }
                });
    }

    private void sendMessage() {
        String text = etMessage.getText().toString().trim();
        if (TextUtils.isEmpty(text)) return;

        String currentUid = mAuth.getUid();
        
        Map<String, Object> messageMap = new HashMap<>();
        messageMap.put("senderId", currentUid);
        messageMap.put("conversationId", conversationId);
        messageMap.put("text", text);
        messageMap.put("type", FirebaseConstants.MSG_TYPE_TEXT);
        messageMap.put("timestamp", FieldValue.serverTimestamp());

        etMessage.setText("");

        // 1. Store message in the top-level collection
        getMessagesCollection()
                .add(messageMap)
                .addOnSuccessListener(docRef -> {
                    docRef.update("messageId", docRef.getId());
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error sending message", e);
                    Toast.makeText(this, "Failed to send message", Toast.LENGTH_SHORT).show();
                });
        
        // 2. Update conversation summary
        Map<String, Object> convData = new HashMap<>();
        convData.put("lastMessage", text);
        convData.put("lastUpdated", FieldValue.serverTimestamp());
        convData.put("lastSenderId", currentUid);
        convData.put("participants", Arrays.asList(currentUid, ownerId));
        
        db.collection(FirebaseConstants.COL_CONVERSATIONS)
                .document(conversationId)
                .set(convData, SetOptions.merge());
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
}
