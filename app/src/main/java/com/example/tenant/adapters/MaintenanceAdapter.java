package com.example.tenant.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.tenant.R;
import com.example.tenant.models.RentalUnit;

import java.util.List;
import java.util.Map;

public class MaintenanceAdapter extends RecyclerView.Adapter<MaintenanceAdapter.MaintenanceViewHolder> {

    private List<Map<String, Object>> requestList;

    public MaintenanceAdapter(List<Map<String, Object>> requestList) {
        this.requestList = requestList;
    }

    public void updateList(List<Map<String, Object>> newList) {
        this.requestList = newList;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public MaintenanceViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_maintenance_card, parent, false);
        return new MaintenanceViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MaintenanceViewHolder holder, int position) {
        Map<String, Object> request = requestList.get(position);
        
        holder.tvCategory.setText((String) request.get("category"));
        holder.tvDescription.setText((String) request.get("description"));
        holder.tvStatus.setText((String) request.get("status"));

        String imageUrl = (String) request.get("imageUrl");
        imageUrl = RentalUnit.sanitizeUrl(imageUrl);
        
        if (imageUrl != null && !imageUrl.isEmpty()) {
            Glide.with(holder.itemView.getContext())
                    .load(imageUrl)
                    .placeholder(R.mipmap.ic_launcher)
                    .centerCrop()
                    .into(holder.ivImage);
        } else {
            holder.ivImage.setImageResource(R.mipmap.ic_launcher);
        }
    }

    @Override
    public int getItemCount() {
        return requestList.size();
    }

    public static class MaintenanceViewHolder extends RecyclerView.ViewHolder {
        ImageView ivImage;
        TextView tvCategory, tvDescription, tvStatus;

        public MaintenanceViewHolder(@NonNull View itemView) {
            super(itemView);
            ivImage = itemView.findViewById(R.id.ivMaintenanceImage);
            tvCategory = itemView.findViewById(R.id.tvMaintenanceCategory);
            tvDescription = itemView.findViewById(R.id.tvMaintenanceDescription);
            tvStatus = itemView.findViewById(R.id.tvMaintenanceStatus);
        }
    }
}
