package com.example.tenant.fragments;

import android.app.AlertDialog;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.tenant.R;
import com.example.tenant.adapters.ConversationAdapter;
import com.example.tenant.models.Conversation;
import com.example.tenant.models.User;
import com.example.tenant.utils.FirebaseConstants;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;

public class MessagesFragment extends Fragment {

    private static final String TAG = "MessagesFragment";
    private RecyclerView rvConversations;
    private ConversationAdapter adapter;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private TextView tvEmptyMessages;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_messages, container, false);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        rvConversations = view.findViewById(R.id.rvConversations);
        tvEmptyMessages = view.findViewById(R.id.tvEmptyMessages);

        setupRecyclerView();
        fetchConversations();

        return view;
    }

    private void setupRecyclerView() {
        adapter = new ConversationAdapter(new ArrayList<>());
        rvConversations.setLayoutManager(new LinearLayoutManager(getContext()));
        rvConversations.setAdapter(adapter);

        adapter.setOnConversationLongClickListener(this::showConversationOptions);
    }

    private void showConversationOptions(Conversation conversation) {
        new AlertDialog.Builder(getContext())
                .setTitle("Delete Conversation")
                .setMessage("Are you sure you want to delete this conversation? This action cannot be undone.")
                .setPositiveButton("Delete", (dialog, which) -> deleteConversation(conversation))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void deleteConversation(Conversation conversation) {
        if (conversation.getConversationId() == null) return;

        db.collection(FirebaseConstants.COL_CONVERSATIONS)
                .document(conversation.getConversationId())
                .delete()
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(getContext(), "Conversation deleted", Toast.LENGTH_SHORT).show();
                    // The snapshot listener in fetchConversations will automatically update the list
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error deleting conversation", e);
                    Toast.makeText(getContext(), "Failed to delete conversation", Toast.LENGTH_SHORT).show();
                });
    }

    private void fetchConversations() {
        String uid = mAuth.getUid();
        if (uid == null) return;

        // Query conversations where current user is a participant
        db.collection(FirebaseConstants.COL_CONVERSATIONS)
                .whereArrayContains("participants", uid)
                .orderBy("lastUpdated", Query.Direction.DESCENDING)
                .addSnapshotListener((value, error) -> {
                    if (error != null) {
                        Log.e(TAG, "Error fetching conversations. Note: An index might be required for this query.", error);
                        return;
                    }
                    
                    if (value != null) {
                        List<Conversation> conversations = new ArrayList<>();
                        for (DocumentSnapshot doc : value.getDocuments()) {
                            Conversation conv = doc.toObject(Conversation.class);
                            if (conv != null) {
                                conv.setConversationId(doc.getId());
                                fetchOtherUserDetails(conv, uid);
                                conversations.add(conv);
                            }
                        }
                        
                        adapter.updateList(conversations);
                        tvEmptyMessages.setVisibility(conversations.isEmpty() ? View.VISIBLE : View.GONE);
                    }
                });
    }

    private void fetchOtherUserDetails(Conversation conv, String currentUid) {
        if (conv.getParticipants() == null) return;
        
        String otherUserId = null;
        for (String participantId : conv.getParticipants()) {
            if (!participantId.equals(currentUid)) {
                otherUserId = participantId;
                break;
            }
        }

        if (otherUserId != null) {
            db.collection(FirebaseConstants.COL_USERS).document(otherUserId)
                    .get()
                    .addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists()) {
                            User otherUser = documentSnapshot.toObject(User.class);
                            if (otherUser != null) {
                                // If the other user is an owner, we prioritize their full name
                                conv.setOtherUserName(otherUser.getFullName());
                                conv.setOtherUserProfileUrl(otherUser.getProfileImageUrl());
                                adapter.notifyDataSetChanged();
                            }
                        }
                    });
        }
    }
}
