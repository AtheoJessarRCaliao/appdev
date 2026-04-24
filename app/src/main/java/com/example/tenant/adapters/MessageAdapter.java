package com.example.tenant.adapters;

import android.app.AlertDialog;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import com.example.tenant.R;
import com.example.tenant.models.Message;
import com.example.tenant.utils.FirebaseConstants;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public class MessageAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final String TAG = "MessageAdapter";
    private static final int TYPE_SENT = 1;
    private static final int TYPE_RECEIVED = 2;

    private List<Message> messageList;
    private String currentUserId;
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("MMM dd, hh:mm a", Locale.getDefault());
    private final SimpleDateFormat justTimeFormat = new SimpleDateFormat("hh:mm a", Locale.getDefault());
    private final SimpleDateFormat dayFormat = new SimpleDateFormat("yyyyMMdd", Locale.getDefault());
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    public MessageAdapter(List<Message> messageList) {
        this.messageList = new ArrayList<>(messageList != null ? messageList : new ArrayList<>());
        this.currentUserId = FirebaseAuth.getInstance().getUid();
    }

    public void updateList(List<Message> newList) {
        if (currentUserId == null) currentUserId = FirebaseAuth.getInstance().getUid();
        
        List<Message> cleanedNewList = newList != null ? new ArrayList<>(newList) : new ArrayList<>();
        
        DiffUtil.DiffResult diffResult = DiffUtil.calculateDiff(new MessageDiffCallback(this.messageList, cleanedNewList));
        this.messageList.clear();
        this.messageList.addAll(cleanedNewList);
        diffResult.dispatchUpdatesTo(this);
    }

    @Override
    public int getItemViewType(int position) {
        Message msg = messageList.get(position);
        if (currentUserId != null && msg.getSenderId() != null && msg.getSenderId().equals(currentUserId)) {
            return TYPE_SENT;
        } else {
            return TYPE_RECEIVED;
        }
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == TYPE_SENT) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_message_sent, parent, false);
            return new SentViewHolder(view);
        } else {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_message_received, parent, false);
            return new ReceivedViewHolder(view);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Message message = messageList.get(position);
        
        String timeDisplay = "";
        if (message.getTimestamp() != null) {
            Date date = message.getTimestamp().toDate();
            String today = dayFormat.format(new Date());
            String msgDay = dayFormat.format(date);
            
            if (today.equals(msgDay)) {
                timeDisplay = justTimeFormat.format(date);
            } else {
                timeDisplay = timeFormat.format(date);
            }
        } else {
            timeDisplay = "Just now";
        }

        if (holder instanceof SentViewHolder) {
            SentViewHolder sentHolder = (SentViewHolder) holder;
            sentHolder.tvMessage.setText(message.getText());
            sentHolder.tvTime.setText(timeDisplay);
            
            sentHolder.itemView.setOnLongClickListener(v -> {
                showDeleteDialog(message, v);
                return true;
            });
            
        } else {
            ReceivedViewHolder receivedHolder = (ReceivedViewHolder) holder;
            receivedHolder.tvMessage.setText(message.getText());
            receivedHolder.tvTime.setText(timeDisplay);

            receivedHolder.itemView.setOnLongClickListener(v -> {
                showDeleteDialog(message, v);
                return true;
            });
        }
    }

    private void showDeleteDialog(Message message, View view) {
        new AlertDialog.Builder(view.getContext())
                .setTitle("Delete Message")
                .setMessage("Are you sure you want to delete this message?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    deleteMessageFromFirestore(message, view);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void deleteMessageFromFirestore(Message message, View view) {
        if (message.getMessageId() != null) {
            db.collection(FirebaseConstants.COL_MESSAGES).document(message.getMessageId()).delete()
                    .addOnSuccessListener(aVoid -> Toast.makeText(view.getContext(), "Message deleted", Toast.LENGTH_SHORT).show())
                    .addOnFailureListener(e -> Log.e(TAG, "Error deleting message", e));
        }
    }

    @Override
    public int getItemCount() {
        return messageList.size();
    }

    static class SentViewHolder extends RecyclerView.ViewHolder {
        TextView tvMessage, tvTime;
        SentViewHolder(@NonNull View itemView) {
            super(itemView);
            tvMessage = itemView.findViewById(R.id.tvMessageSent);
            tvTime = itemView.findViewById(R.id.tvTimeSent);
        }
    }

    static class ReceivedViewHolder extends RecyclerView.ViewHolder {
        TextView tvMessage, tvTime;
        ReceivedViewHolder(@NonNull View itemView) {
            super(itemView);
            tvMessage = itemView.findViewById(R.id.tvMessageReceived);
            tvTime = itemView.findViewById(R.id.tvTimeReceived);
        }
    }

    private static class MessageDiffCallback extends DiffUtil.Callback {
        private final List<Message> oldList;
        private final List<Message> newList;

        public MessageDiffCallback(List<Message> oldList, List<Message> newList) {
            this.oldList = oldList;
            this.newList = newList;
        }

        @Override
        public int getOldListSize() {
            return oldList.size();
        }

        @Override
        public int getNewListSize() {
            return newList.size();
        }

        @Override
        public boolean areItemsTheSame(int oldItemPosition, int newItemPosition) {
            Message oldMsg = oldList.get(oldItemPosition);
            Message newMsg = newList.get(newItemPosition);
            if (oldMsg.getMessageId() != null && newMsg.getMessageId() != null) {
                return oldMsg.getMessageId().equals(newMsg.getMessageId());
            }
            return Objects.equals(oldMsg.getText(), newMsg.getText()) && 
                   Objects.equals(oldMsg.getTimestamp(), newMsg.getTimestamp());
        }

        @Override
        public boolean areContentsTheSame(int oldItemPosition, int newItemPosition) {
            return Objects.equals(oldList.get(oldItemPosition).getText(), newList.get(newItemPosition).getText()) &&
                   Objects.equals(oldList.get(oldItemPosition).getTimestamp(), newList.get(newItemPosition).getTimestamp());
        }
    }
}
