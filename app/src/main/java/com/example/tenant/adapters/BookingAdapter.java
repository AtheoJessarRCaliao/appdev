package com.example.tenant.adapters;

import android.content.Context;
import android.content.ContextWrapper;
import android.graphics.Color;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.example.tenant.R;
import com.example.tenant.fragments.BookingDetailFragment;
import com.example.tenant.models.Booking;
import com.example.tenant.models.RentalUnit;
import com.example.tenant.utils.FirebaseConstants;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

public class BookingAdapter extends RecyclerView.Adapter<BookingAdapter.BookingViewHolder> {

    private static final String TAG = "BookingAdapter";
    private List<Booking> bookingList;
    private SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault());
    private FirebaseFirestore db = FirebaseFirestore.getInstance();
    private OnBookingLongClickListener longClickListener;

    public interface OnBookingLongClickListener {
        void onBookingLongClick(Booking booking);
    }

    public BookingAdapter(List<Booking> bookingList) {
        this.bookingList = bookingList;
    }

    public void setOnBookingLongClickListener(OnBookingLongClickListener listener) {
        this.longClickListener = listener;
    }

    public void updateList(List<Booking> newList) {
        this.bookingList = newList;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public BookingViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_booking_card, parent, false);
        return new BookingViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull BookingViewHolder holder, int position) {
        Booking booking = bookingList.get(position);
        
        holder.itemView.setVisibility(View.VISIBLE);
        holder.tvBookingUnitTitle.setText("Loading...");
        holder.tvBookingBasePrice.setText("₱0.00/night");
        holder.ivBookingUnitImage.setImageResource(R.mipmap.ic_launcher);

        // Bind Date Issued
        if (booking.getCreatedAt() != null) {
            holder.tvDateIssued.setText("Issued: " + sdf.format(booking.getCreatedAt().toDate()));
        } else {
            holder.tvDateIssued.setText("Issued: N/A");
        }

        // 1. Fetch fresh unit data
        if (booking.getUnitId() != null) {
            db.collection(FirebaseConstants.COL_UNITS).document(booking.getUnitId())
                    .get()
                    .addOnSuccessListener(documentSnapshot -> {
                        RentalUnit unit = documentSnapshot.toObject(RentalUnit.class);
                        if (unit != null) {
                            unit.setUnitId(documentSnapshot.getId());
                            unit.discoverImages(documentSnapshot.getData());
                            
                            displayUnitInfo(holder, unit);
                            holder.itemView.setOnClickListener(v -> openDetails(v, booking, unit));
                        } else {
                            holder.tvBookingUnitTitle.setText("Unit details unavailable");
                        }
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Error fetching unit: " + booking.getUnitId(), e);
                        holder.tvBookingUnitTitle.setText("Error loading unit details");
                    });
        }

        // 2. Fetch ACCURATE live status from master collection
        if (booking.getBookingId() != null) {
            db.collection(FirebaseConstants.COL_BOOKINGS).document(booking.getBookingId())
                    .addSnapshotListener((doc, e) -> {
                        if (doc != null && doc.exists()) {
                            String liveStatus = doc.getString("status");
                            booking.setStatus(liveStatus);
                            
                            holder.tvBookingStatus.setText(getFriendlyStatus(liveStatus));
                            setupStatusBadge(holder.tvBookingStatus, liveStatus);
                            setupActionButtons(holder, booking);
                        }
                    });
        }
        
        if (booking.getStartDate() != null && booking.getEndDate() != null) {
            String dates = sdf.format(booking.getStartDate().toDate()) + " - " + sdf.format(booking.getEndDate().toDate());
            holder.tvBookingDates.setText(dates);
        }
        
        holder.tvBookingPrice.setText(String.format(Locale.getDefault(), "₱%,.2f", booking.getTotalPrice()));

        holder.itemView.setOnLongClickListener(v -> {
            if (longClickListener != null) {
                longClickListener.onBookingLongClick(booking);
                return true;
            }
            return false;
        });
    }

    private String getFriendlyStatus(String status) {
        if (status == null) return "Unknown";
        switch (status) {
            case FirebaseConstants.BOOKING_REQUESTED: return "For Approval";
            case FirebaseConstants.BOOKING_PENDING_PAYMENT: return "To Pay";
            case FirebaseConstants.BOOKING_CONFIRMED: return "Booked";
            case FirebaseConstants.BOOKING_COMPLETED: return "Finished";
            case FirebaseConstants.BOOKING_CANCELLED: return "Cancelled";
            default: return status.replace("_", " ");
        }
    }

    private void setupStatusBadge(TextView tvStatus, String status) {
        if (status == null) status = FirebaseConstants.BOOKING_REQUESTED;
        switch (status) {
            case FirebaseConstants.BOOKING_CONFIRMED:
            case FirebaseConstants.BOOKING_COMPLETED:
                tvStatus.setTextColor(Color.parseColor("#388E3C"));
                tvStatus.getBackground().setTint(Color.parseColor("#E8F5E9"));
                break;
            case FirebaseConstants.BOOKING_CANCELLED:
                tvStatus.setTextColor(Color.parseColor("#D32F2F"));
                tvStatus.getBackground().setTint(Color.parseColor("#FFEBEE"));
                break;
            case FirebaseConstants.BOOKING_PENDING_PAYMENT:
                tvStatus.setTextColor(Color.parseColor("#1976D2"));
                tvStatus.getBackground().setTint(Color.parseColor("#E3F2FD"));
                break;
            default: // REQUESTED
                tvStatus.setTextColor(Color.parseColor("#F57C00"));
                tvStatus.getBackground().setTint(Color.parseColor("#FFF3E0"));
                break;
        }
    }

    private void setupActionButtons(BookingViewHolder holder, Booking booking) {
        String status = booking.getStatus();
        String method = booking.getPaymentMethod();
        
        holder.btnPayNow.setVisibility(View.GONE);
        holder.btnCancel.setVisibility(View.GONE);

        if (FirebaseConstants.BOOKING_REQUESTED.equals(status)) {
            holder.btnCancel.setVisibility(View.VISIBLE);
        } else if (FirebaseConstants.BOOKING_PENDING_PAYMENT.equals(status)) {
            if (!"CASH_ON_ARRIVAL".equals(method)) {
                holder.btnPayNow.setVisibility(View.VISIBLE);
            }
            holder.btnCancel.setVisibility(View.VISIBLE);
        }

        holder.btnPayNow.setOnClickListener(v -> {
            db.collection(FirebaseConstants.COL_UNITS).document(booking.getUnitId()).get()
                    .addOnSuccessListener(doc -> {
                        RentalUnit unit = doc.toObject(RentalUnit.class);
                        if (unit != null) {
                            unit.setUnitId(doc.getId());
                            unit.discoverImages(doc.getData());
                            openDetails(v, booking, unit);
                        }
                    });
        });

        holder.btnCancel.setOnClickListener(v -> {
            showCancelConfirmation(v.getContext(), booking);
        });
    }

    private void showCancelConfirmation(Context context, Booking booking) {
        new MaterialAlertDialogBuilder(context)
                .setTitle("Cancel Booking")
                .setMessage("Are you sure you want to cancel this booking?")
                .setPositiveButton("Yes, Cancel", (dialog, which) -> {
                    db.collection(FirebaseConstants.COL_BOOKINGS)
                            .document(booking.getBookingId())
                            .update("status", FirebaseConstants.BOOKING_CANCELLED)
                            .addOnSuccessListener(aVoid -> Toast.makeText(context, "Booking cancelled", Toast.LENGTH_SHORT).show())
                            .addOnFailureListener(e -> Toast.makeText(context, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                })
                .setNegativeButton("No", null)
                .show();
    }

    private void openDetails(View v, Booking booking, RentalUnit unit) {
        AppCompatActivity activity = getAppCompatActivity(v.getContext());
        if (activity != null) {
            BookingDetailFragment detailFragment = BookingDetailFragment.newInstance(booking, unit);
            activity.getSupportFragmentManager().beginTransaction()
                    .replace(R.id.nav_host_fragment, detailFragment)
                    .addToBackStack(null)
                    .commit();
        } else {
            Log.e(TAG, "Could not find AppCompatActivity from context");
        }
    }

    private AppCompatActivity getAppCompatActivity(Context context) {
        while (context instanceof ContextWrapper) {
            if (context instanceof AppCompatActivity) {
                return (AppCompatActivity) context;
            }
            context = ((ContextWrapper) context).getBaseContext();
        }
        return null;
    }

    private void displayUnitInfo(BookingViewHolder holder, RentalUnit unit) {
        holder.tvBookingUnitTitle.setText(unit.getTitle());
        holder.tvBookingBasePrice.setText(String.format(Locale.getDefault(), "₱%,.2f/night", unit.getBasePrice()));

        // Use the safe URL method from RentalUnit model to ensure HTTPS
        String imageUrl = unit.getSafeImageUrl();
        
        Glide.with(holder.itemView.getContext())
                .load(imageUrl)
                .transition(DrawableTransitionOptions.withCrossFade())
                .placeholder(R.mipmap.ic_launcher)
                .error(R.mipmap.ic_launcher)
                .centerCrop()
                .into(holder.ivBookingUnitImage);
    }

    @Override
    public int getItemCount() {
        return bookingList.size();
    }

    public static class BookingViewHolder extends RecyclerView.ViewHolder {
        ImageView ivBookingUnitImage;
        TextView tvBookingUnitTitle, tvBookingDates, tvBookingStatus, tvBookingPrice, tvBookingBasePrice, tvDateIssued;
        MaterialButton btnPayNow, btnCancel;

        public BookingViewHolder(@NonNull View itemView) {
            super(itemView);
            ivBookingUnitImage = itemView.findViewById(R.id.ivBookingUnitImage);
            tvBookingUnitTitle = itemView.findViewById(R.id.tvBookingUnitTitle);
            tvBookingDates = itemView.findViewById(R.id.tvBookingDates);
            tvBookingStatus = itemView.findViewById(R.id.tvBookingStatus);
            tvBookingPrice = itemView.findViewById(R.id.tvBookingPrice);
            tvBookingBasePrice = itemView.findViewById(R.id.tvBookingBasePrice);
            tvDateIssued = itemView.findViewById(R.id.tvDateIssued);
            
            btnPayNow = itemView.findViewById(R.id.btnPayNow);
            btnCancel = itemView.findViewById(R.id.btnCancelBookingCard);
        }
    }
}
