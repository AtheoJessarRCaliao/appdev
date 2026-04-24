package com.example.tenant.adapters;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.Animation;
import android.view.animation.ScaleAnimation;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.Target;
import com.example.tenant.ListingDetailActivity;
import com.example.tenant.R;
import com.example.tenant.models.RentalUnit;
import com.example.tenant.utils.FirebaseConstants;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class UnitAdapter extends RecyclerView.Adapter<UnitAdapter.UnitViewHolder> {

    private static final String TAG = "UnitAdapter";
    private List<RentalUnit> unitList;
    private List<String> favoriteIds = new ArrayList<>();
    private FirebaseFirestore db = FirebaseFirestore.getInstance();
    private String currentUid = FirebaseAuth.getInstance().getUid();

    public UnitAdapter(List<RentalUnit> unitList) {
        this.unitList = unitList;
        fetchFavorites();
    }

    public void updateList(List<RentalUnit> newList) {
        this.unitList = newList;
        notifyDataSetChanged();
    }

    private void fetchFavorites() {
        if (currentUid == null) return;
        db.collection(FirebaseConstants.COL_USERS).document(currentUid)
                .addSnapshotListener((value, error) -> {
                    if (value != null && value.exists()) {
                        favoriteIds = (List<String>) value.get("favorites");
                        if (favoriteIds == null) favoriteIds = new ArrayList<>();
                        notifyDataSetChanged();
                    }
                });
    }

    @NonNull
    @Override
    public UnitViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_unit_card, parent, false);
        return new UnitViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull UnitViewHolder holder, int position) {
        RentalUnit unit = unitList.get(position);
        holder.tvUnitTitle.setText(unit.getTitle());
        holder.tvLocation.setText(unit.getAddress());
        
        // holder.tvPrice.setText(String.format(Locale.getDefault(), "₱%,.2f", unit.getBasePrice()));
        // Removing the base price display on the initial card as requested.
        holder.tvPrice.setVisibility(View.GONE);
        if (holder.tvPerNight != null) holder.tvPerNight.setVisibility(View.GONE);
        
        // Status display removed as per UI changes in item_unit_card.xml

        // Fix: Use the safe image URL method which handles protocol conversion and Cloudinary URLs
        String imageUrl = unit.getSafeImageUrl();
        if (imageUrl != null) {
            Glide.with(holder.itemView.getContext())
                    .load(imageUrl)
                    .transition(DrawableTransitionOptions.withCrossFade())
                    .placeholder(R.mipmap.ic_launcher)
                    .error(R.mipmap.ic_launcher)
                    .centerCrop()
                    .listener(new RequestListener<Drawable>() {
                        @Override
                        public boolean onLoadFailed(@Nullable GlideException e, Object model, Target<Drawable> target, boolean isFirstResource) {
                            Log.e(TAG, "Image load failed for URL: " + imageUrl, e);
                            return false; 
                        }

                        @Override
                        public boolean onResourceReady(Drawable resource, Object model, Target<Drawable> target, DataSource dataSource, boolean isFirstResource) {
                            return false;
                        }
                    })
                    .into(holder.ivUnitImage);
        } else {
            // Unit has no image in DB, show default launcher icon
            holder.ivUnitImage.setImageResource(R.mipmap.ic_launcher);
        }

        // Wishlist logic
        boolean isFavorited = favoriteIds.contains(unit.getUnitId());
        holder.btnFavorite.setImageResource(isFavorited ? android.R.drawable.btn_star_big_on : android.R.drawable.btn_star_big_off);
        holder.btnFavorite.setColorFilter(isFavorited ? Color.parseColor("#FFD700") : Color.WHITE);

        holder.btnFavorite.setOnClickListener(v -> {
            animateHeart(holder.btnFavorite);
            toggleFavorite(v.getContext(), unit.getUnitId(), isFavorited);
        });

        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(v.getContext(), ListingDetailActivity.class);
            intent.putExtra("UNIT_ID", unit.getUnitId());
            v.getContext().startActivity(intent);
        });
    }

    private void animateHeart(View view) {
        ScaleAnimation scaleAnimation = new ScaleAnimation(0.7f, 1.0f, 0.7f, 1.0f,
                Animation.RELATIVE_TO_SELF, 0.5f, Animation.RELATIVE_TO_SELF, 0.5f);
        scaleAnimation.setDuration(200);
        view.startAnimation(scaleAnimation);
    }

    private void toggleFavorite(Context context, String unitId, boolean isCurrentlyFavorited) {
        if (currentUid == null) {
            Toast.makeText(context, "Please login to add to wishlist", Toast.LENGTH_SHORT).show();
            return;
        }
        
        if (isCurrentlyFavorited) {
            db.collection(FirebaseConstants.COL_USERS).document(currentUid)
                    .update("favorites", FieldValue.arrayRemove(unitId))
                    .addOnSuccessListener(aVoid -> showWishlistStatusDialog(context, false));
        } else {
            db.collection(FirebaseConstants.COL_USERS).document(currentUid)
                    .update("favorites", FieldValue.arrayUnion(unitId))
                    .addOnSuccessListener(aVoid -> showWishlistStatusDialog(context, true));
        }
    }

    private void showWishlistStatusDialog(Context context, boolean isAdded) {
        View dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_wishlist_status, null);
        TextView tvMessage = dialogView.findViewById(R.id.tvWishlistMessage);
        ImageView ivIcon = dialogView.findViewById(R.id.ivWishlistIcon);
        View frame = dialogView.findViewById(R.id.frameWishlistIcon);

        if (isAdded) {
            tvMessage.setText("Added to Wishlist");
            ivIcon.setImageResource(android.R.drawable.btn_star_big_on);
            ivIcon.setColorFilter(Color.parseColor("#FFD700")); 
            frame.getBackground().setTint(Color.parseColor("#FFF9C4")); 
        } else {
            tvMessage.setText("Removed from Wishlist");
            ivIcon.setImageResource(android.R.drawable.btn_star_big_off);
            ivIcon.setColorFilter(Color.parseColor("#757575")); 
            frame.getBackground().setTint(Color.parseColor("#F5F5F5")); 
        }

        AlertDialog dialog = new AlertDialog.Builder(context)
                .setView(dialogView)
                .setCancelable(true)
                .create();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
            WindowManager.LayoutParams params = dialog.getWindow().getAttributes();
            params.gravity = Gravity.BOTTOM;
            params.y = 100; 
            dialog.getWindow().setAttributes(params);
            dialog.getWindow().setWindowAnimations(android.R.style.Animation_Toast);
        }
        dialog.show();
        new Handler(Looper.getMainLooper()).postDelayed(dialog::dismiss, 1200);
    }

    @Override
    public int getItemCount() {
        return unitList != null ? unitList.size() : 0;
    }

    public static class UnitViewHolder extends RecyclerView.ViewHolder {
        ImageView ivUnitImage;
        ImageButton btnFavorite;
        TextView tvPrice, tvUnitTitle, tvLocation, tvRating, tvPerNight;

        public UnitViewHolder(@NonNull View itemView) {
            super(itemView);
            ivUnitImage = itemView.findViewById(R.id.ivUnitImage);
            btnFavorite = itemView.findViewById(R.id.btnFavorite);
            tvPrice = itemView.findViewById(R.id.tvPrice);
            tvPerNight = itemView.findViewById(R.id.tvPerNight); // Need to add ID in XML
            tvUnitTitle = itemView.findViewById(R.id.tvUnitTitle);
            tvLocation = itemView.findViewById(R.id.tvLocation);
            tvRating = itemView.findViewById(R.id.tvRating);
        }
    }
}
