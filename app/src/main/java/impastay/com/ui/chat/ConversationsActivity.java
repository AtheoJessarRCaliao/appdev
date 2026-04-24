package impastay.com.ui.chat;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;
import impastay.com.R;
import impastay.com.core.constants.FirestoreContract;
import impastay.com.core.models.Conversation;
import java.util.ArrayList;
import java.util.List;

public class ConversationsActivity extends AppCompatActivity {

    private RecyclerView rvConversations;
    private TextView tvEmpty;
    private ProgressBar progressBar;
    private FirebaseFirestore db;
    private String currentUserId;
    private ConversationsAdapter adapter;
    private List<Conversation> conversations = new ArrayList<>();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_conversations);

        db = FirebaseFirestore.getInstance();
        currentUserId = FirebaseAuth.getInstance().getUid();

        rvConversations = findViewById(R.id.rvConversations);
        tvEmpty = findViewById(R.id.tvEmpty);
        progressBar = findViewById(R.id.progressBar);

        View btnBack = findViewById(R.id.btnBack);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }

        adapter = new ConversationsAdapter(conversations, currentUserId, new ConversationsAdapter.OnConversationClickListener() {
            @Override
            public void onConversationClick(Conversation conversation) {
                if (conversation == null || conversation.id == null) return;

                Intent intent = new Intent(ConversationsActivity.this, ChatActivity.class);
                intent.putExtra("conversationId", conversation.id);
                
                String otherId = null;
                if (conversation.participants != null) {
                    for (String id : conversation.participants) {
                        if (id != null && !id.equals(currentUserId)) {
                            otherId = id;
                            break;
                        }
                    }
                }
                
                if (otherId != null) {
                    intent.putExtra("otherParticipantId", otherId);
                    startActivity(intent);
                }
            }

            @Override
            public void onConversationLongClick(Conversation conversation) {
                showDeleteDialog(conversation);
            }
        });

        rvConversations.setLayoutManager(new LinearLayoutManager(this));
        rvConversations.setAdapter(adapter);

        loadConversations();
    }

    private void showDeleteDialog(Conversation conversation) {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_delete_confirmation, null);
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setView(dialogView)
                .setBackground(getDrawable(android.R.color.transparent))
                .create();

        MaterialButton btnDelete = dialogView.findViewById(R.id.btnConfirmDelete);
        MaterialButton btnCancel = dialogView.findViewById(R.id.btnCancelDelete);

        btnDelete.setOnClickListener(v -> {
            deleteConversation(conversation);
            dialog.dismiss();
        });

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        dialog.show();
    }

    private void deleteConversation(Conversation conversation) {
        if (conversation.id == null) return;

        progressBar.setVisibility(View.VISIBLE);
        
        // Fetch all messages belonging to this conversation first
        db.collection(FirestoreContract.COLLECTION_MESSAGES)
            .whereEqualTo("conversationId", conversation.id)
            .get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                WriteBatch batch = db.batch();
                
                // Delete the main conversation document
                batch.delete(db.collection(FirestoreContract.COLLECTION_CONVERSATIONS).document(conversation.id));
                
                // Delete every message inside this conversation
                for (DocumentSnapshot doc : queryDocumentSnapshots.getDocuments()) {
                    batch.delete(doc.getReference());
                }
                
                batch.commit().addOnCompleteListener(task -> {
                    progressBar.setVisibility(View.GONE);
                    if (task.isSuccessful()) {
                        showSuccessDialog();
                    } else {
                        Toast.makeText(this, "Failed to delete conversation", Toast.LENGTH_SHORT).show();
                    }
                });
            })
            .addOnFailureListener(e -> {
                progressBar.setVisibility(View.GONE);
                Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            });
    }

    private void showSuccessDialog() {
        View successView = LayoutInflater.from(this).inflate(R.layout.dialog_success, null);
        AlertDialog successDialog = new MaterialAlertDialogBuilder(this)
                .setView(successView)
                .setBackground(getDrawable(android.R.color.transparent))
                .create();
        
        TextView tvMsg = successView.findViewById(R.id.tvSuccessMessage);
        if (tvMsg != null) tvMsg.setText("Conversation and all messages deleted successfully.");

        MaterialButton btnOk = successView.findViewById(R.id.btnSuccessDone);
        if (btnOk != null) btnOk.setOnClickListener(v -> successDialog.dismiss());

        successDialog.show();
    }

    private void loadConversations() {
        if (currentUserId == null) return;
        
        progressBar.setVisibility(View.VISIBLE);
        db.collection(FirestoreContract.COLLECTION_CONVERSATIONS)
            .whereArrayContains("participants", currentUserId)
            .addSnapshotListener((value, error) -> {
                if (!isFinishing()) {
                    progressBar.setVisibility(View.GONE);
                    if (value != null) {
                        conversations.clear();
                        for (int i = 0; i < value.getDocuments().size(); i++) {
                            Conversation conv = value.getDocuments().get(i).toObject(Conversation.class);
                            if (conv != null) {
                                conv.id = value.getDocuments().get(i).getId();
                                conversations.add(conv);
                            }
                        }
                        
                        if (conversations.isEmpty()) {
                            tvEmpty.setVisibility(View.VISIBLE);
                            rvConversations.setVisibility(View.GONE);
                        } else {
                            tvEmpty.setVisibility(View.GONE);
                            rvConversations.setVisibility(View.VISIBLE);
                            adapter.notifyDataSetChanged();
                        }
                    }
                }
            });
    }

    private static class ConversationsAdapter extends RecyclerView.Adapter<ConversationsAdapter.ViewHolder> {
        private List<Conversation> items;
        private String currentUserId;
        private OnConversationClickListener listener;
        private FirebaseFirestore db = FirebaseFirestore.getInstance();

        interface OnConversationClickListener {
            void onConversationClick(Conversation conversation);
            void onConversationLongClick(Conversation conversation);
        }

        ConversationsAdapter(List<Conversation> items, String currentUserId, OnConversationClickListener listener) {
            this.items = items;
            this.currentUserId = currentUserId;
            this.listener = listener;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_conversation, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Conversation conversation = items.get(position);
            holder.tvLastMessage.setText(conversation.lastMessage != null ? conversation.lastMessage : "No messages yet");
            
            holder.tvName.setText("Loading...");

            String otherId = null;
            if (conversation.participants != null) {
                for (String id : conversation.participants) {
                    if (id != null && !id.equals(currentUserId)) {
                        otherId = id;
                        break;
                    }
                }
            }

            if (otherId != null) {
                db.collection(FirestoreContract.COLLECTION_USERS).document(otherId).get()
                    .addOnSuccessListener(doc -> {
                        if (doc.exists()) {
                            String name = doc.getString("name");
                            if (name != null) holder.tvName.setText(name);
                            else holder.tvName.setText("Guest User");
                        } else {
                            holder.tvName.setText("Guest User");
                        }
                    })
                    .addOnFailureListener(e -> holder.tvName.setText("Guest User"));
            } else {
                holder.tvName.setText("System Message");
            }

            holder.itemView.setOnClickListener(v -> listener.onConversationClick(conversation));
            holder.itemView.setOnLongClickListener(v -> {
                listener.onConversationLongClick(conversation);
                return true;
            });
        }

        @Override
        public int getItemCount() { return items.size(); }

        static class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvName, tvLastMessage;
            ViewHolder(View v) {
                super(v);
                tvName = v.findViewById(R.id.tvParticipantName);
                tvLastMessage = v.findViewById(R.id.tvLastMessage);
            }
        }
    }
}
