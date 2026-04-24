package com.example.tenant.adapters;

import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.tenant.ChatActivity;
import com.example.tenant.R;
import com.example.tenant.models.Conversation;
import com.example.tenant.models.RentalUnit;
import com.google.firebase.auth.FirebaseAuth;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

public class ConversationAdapter extends RecyclerView.Adapter<ConversationAdapter.ConversationViewHolder> {

    private List<Conversation> conversationList;
    private SimpleDateFormat sdf = new SimpleDateFormat("hh:mm a", Locale.getDefault());
    private String currentUserId;
    private OnConversationLongClickListener longClickListener;

    public interface OnConversationLongClickListener {
        void onConversationLongClick(Conversation conversation);
    }

    public ConversationAdapter(List<Conversation> conversationList) {
        this.conversationList = conversationList;
        this.currentUserId = FirebaseAuth.getInstance().getUid();
    }

    public void setOnConversationLongClickListener(OnConversationLongClickListener listener) {
        this.longClickListener = listener;
    }

    public void updateList(List<Conversation> newList) {
        this.conversationList = newList;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ConversationViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_conversation, parent, false);
        return new ConversationViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ConversationViewHolder holder, int position) {
        Conversation conv = conversationList.get(position);
        
        // Display Owner's name or fallback
        holder.tvUserName.setText(conv.getOtherUserName() != null ? conv.getOtherUserName() : "Property Owner");
        
        // Prefix with "You: " if current user sent the last message
        String lastMsg = conv.getLastMessage() != null ? conv.getLastMessage() : "";
        if (currentUserId != null && currentUserId.equals(conv.getLastSenderId())) {
            holder.tvLastMessage.setText("You: " + lastMsg);
        } else {
            holder.tvLastMessage.setText(lastMsg);
        }
        
        if (conv.getLastUpdated() != null) {
            holder.tvTime.setText(sdf.format(conv.getLastUpdated().toDate()));
        }

        String profileUrl = RentalUnit.sanitizeUrl(conv.getOtherUserProfileUrl());
        Glide.with(holder.itemView.getContext())
                .load(profileUrl)
                .placeholder(R.drawable.impa)
                .error(R.drawable.impa)
                .circleCrop()
                .into(holder.ivUserAvatar);

        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(v.getContext(), ChatActivity.class);
            intent.putExtra("CONVERSATION_ID", conv.getConversationId());
            
            String otherId = "";
            if (conv.getParticipants() != null) {
                for (String p : conv.getParticipants()) {
                    if (!p.equals(currentUserId)) {
                        otherId = p;
                        break;
                    }
                }
            }
            intent.putExtra("OWNER_ID", otherId);
            v.getContext().startActivity(intent);
        });

        holder.itemView.setOnLongClickListener(v -> {
            if (longClickListener != null) {
                longClickListener.onConversationLongClick(conv);
                return true;
            }
            return false;
        });
    }

    @Override
    public int getItemCount() {
        return conversationList.size();
    }

    public static class ConversationViewHolder extends RecyclerView.ViewHolder {
        ImageView ivUserAvatar;
        TextView tvUserName, tvTime, tvLastMessage;

        public ConversationViewHolder(@NonNull View itemView) {
            super(itemView);
            ivUserAvatar = itemView.findViewById(R.id.ivUserAvatar);
            tvUserName = itemView.findViewById(R.id.tvUserName);
            tvTime = itemView.findViewById(R.id.tvTime);
            tvLastMessage = itemView.findViewById(R.id.tvLastMessage);
        }
    }
}
