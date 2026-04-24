package com.example.tenant.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.tenant.R;

import java.util.List;

public class AmenityAdapter extends RecyclerView.Adapter<AmenityAdapter.AmenityViewHolder> {

    private List<String> amenities;

    public AmenityAdapter(List<String> amenities) {
        this.amenities = amenities;
    }

    @NonNull
    @Override
    public AmenityViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_amenity, parent, false);
        return new AmenityViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull AmenityViewHolder holder, int position) {
        String amenity = amenities.get(position);
        holder.tvAmenityName.setText(amenity);
        
        // Simple icon mapping based on name
        int iconRes = R.drawable.ic_home; // default
        String lower = amenity.toLowerCase();
        if (lower.contains("wifi") || lower.contains("internet")) iconRes = R.drawable.ic_explore; // Using explore as proxy if wifi icon not found
        else if (lower.contains("pool")) iconRes = R.drawable.ic_explore;
        else if (lower.contains("parking")) iconRes = R.drawable.ic_explore;
        else if (lower.contains("security")) iconRes = R.drawable.ic_security;
        else if (lower.contains("kitchen") || lower.contains("cooking")) iconRes = R.drawable.ic_home;
        
        holder.ivAmenityIcon.setImageResource(iconRes);
    }

    @Override
    public int getItemCount() {
        return amenities != null ? amenities.size() : 0;
    }

    static class AmenityViewHolder extends RecyclerView.ViewHolder {
        ImageView ivAmenityIcon;
        TextView tvAmenityName;

        public AmenityViewHolder(@NonNull View view) {
            super(view);
            ivAmenityIcon = view.findViewById(R.id.ivAmenityIcon);
            tvAmenityName = view.findViewById(R.id.tvAmenityName);
        }
    }
}
