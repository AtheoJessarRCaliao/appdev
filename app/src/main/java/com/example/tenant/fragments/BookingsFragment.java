package com.example.tenant.fragments;

import android.app.AlertDialog;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.media.AudioAttributes;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.airbnb.lottie.LottieAnimationView;
import com.example.tenant.R;
import com.example.tenant.adapters.BookingAdapter;
import com.example.tenant.models.Booking;
import com.example.tenant.models.Notification;
import com.example.tenant.utils.FirebaseConstants;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentChange;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BookingsFragment extends Fragment {

    private static final String TAG = "BookingsFragment";
    private static final String CHANNEL_ID = "booking_status_channel_v2"; // Changed ID to force recreation with sound
    
    private RecyclerView rvBookings;
    private BookingAdapter bookingAdapter;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private TextView tvEmptyBookings;
    private LottieAnimationView progressBar;
    private ChipGroup cgBookingStatus;
    private ListenerRegistration bookingsListener;
    
    private String currentStatusFilter = "All";
    private final Map<String, String> bookingStatusMap = new HashMap<>();
    private boolean isInitialLoad = true;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_bookings, container, false);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        rvBookings = view.findViewById(R.id.rvBookings);
        tvEmptyBookings = view.findViewById(R.id.tvEmptyBookings);
        progressBar = view.findViewById(R.id.pbBookings);
        cgBookingStatus = view.findViewById(R.id.cgBookingStatus);

        setupRecyclerView();
        setupFilters();
        createNotificationChannel();
        
        fetchBookings();

        return view;
    }

    private void setupRecyclerView() {
        bookingAdapter = new BookingAdapter(new ArrayList<>());
        rvBookings.setLayoutManager(new LinearLayoutManager(getContext()));
        rvBookings.setAdapter(bookingAdapter);

        bookingAdapter.setOnBookingLongClickListener(this::showBookingOptions);
    }

    private void showBookingOptions(Booking booking) {
        String status = booking.getStatus();
        
        // Only allow cancellation if it's REQUESTED or PENDING_PAYMENT
        if (FirebaseConstants.BOOKING_REQUESTED.equals(status) || 
            FirebaseConstants.BOOKING_PENDING_PAYMENT.equals(status)) {
            
            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Booking Options")
                    .setItems(new CharSequence[]{"Cancel Booking"}, (dialog, which) -> {
                        if (which == 0) {
                            confirmCancelBooking(booking);
                        }
                    })
                    .show();
        } else {
            Toast.makeText(getContext(), "This booking cannot be cancelled.", Toast.LENGTH_SHORT).show();
        }
    }

    private void confirmCancelBooking(Booking booking) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Cancel Booking")
                .setMessage("Are you sure you want to cancel this booking?")
                .setPositiveButton("Yes, Cancel", (dialog, which) -> {
                    db.collection(FirebaseConstants.COL_BOOKINGS)
                            .document(booking.getBookingId())
                            .update("status", FirebaseConstants.BOOKING_CANCELLED)
                            .addOnSuccessListener(aVoid -> Toast.makeText(getContext(), "Booking cancelled", Toast.LENGTH_SHORT).show())
                            .addOnFailureListener(e -> Toast.makeText(getContext(), "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                })
                .setNegativeButton("No", null)
                .show();
    }

    private void setupFilters() {
        cgBookingStatus.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                currentStatusFilter = "All";
                group.check(R.id.chipStatusAll);
            } else {
                Chip chip = group.findViewById(checkedIds.get(0));
                if (chip != null) {
                    currentStatusFilter = chip.getText().toString();
                }
            }
            isInitialLoad = true; 
            fetchBookings();
        });
    }

    private void fetchBookings() {
        if (bookingsListener != null) {
            bookingsListener.remove();
            bookingsListener = null;
        }
        
        String uid = mAuth.getUid();
        if (uid == null) return;

        if (progressBar != null) {
            progressBar.setVisibility(View.VISIBLE);
            progressBar.playAnimation();
        }

        Query query = db.collection(FirebaseConstants.COL_BOOKINGS)
                .whereEqualTo("tenantId", uid);

        if (!"All".equalsIgnoreCase(currentStatusFilter)) {
            String statusValue = mapFilterToStatus(currentStatusFilter);
            if (statusValue != null) {
                query = query.whereEqualTo("status", statusValue);
            }
        }
        
        bookingsListener = query.addSnapshotListener((value, error) -> {
            if (progressBar != null) {
                progressBar.setVisibility(View.GONE);
                progressBar.cancelAnimation();
            }
            
            if (error != null) {
                Log.e(TAG, "Error fetching bookings", error);
                return;
            }

            if (value != null) {
                List<Booking> bookings = new ArrayList<>();
                for (DocumentChange dc : value.getDocumentChanges()) {
                    DocumentSnapshot doc = dc.getDocument();
                    String bookingId = doc.getId();
                    String status = doc.getString("status");
                    
                    if (dc.getType() == DocumentChange.Type.MODIFIED) {
                        String oldStatus = bookingStatusMap.get(bookingId);
                        if (oldStatus != null && !oldStatus.equals(status)) {
                            notifyStatusChange(bookingId, status);
                            saveNotificationToFirestore(status);
                        }
                    }
                    bookingStatusMap.put(bookingId, status);
                }

                for (DocumentSnapshot doc : value.getDocuments()) {
                    Booking b = doc.toObject(Booking.class);
                    if (b != null) {
                        b.setBookingId(doc.getId());
                        bookings.add(b);
                    }
                }

                Collections.sort(bookings, (b1, b2) -> {
                    if (b1.getCreatedAt() == null || b2.getCreatedAt() == null) return 0;
                    return b2.getCreatedAt().compareTo(b1.getCreatedAt());
                });

                bookingAdapter.updateList(bookings);
                
                boolean isEmpty = bookings.isEmpty();
                tvEmptyBookings.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
                rvBookings.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
                
                if (isEmpty) {
                    tvEmptyBookings.setText("No bookings found for: " + currentStatusFilter);
                }
                
                isInitialLoad = false;
            }
        });
    }

    private void saveNotificationToFirestore(String newStatus) {
        String uid = mAuth.getUid();
        if (uid == null) return;

        Notification notif = new Notification();
        notif.setReceiverId(uid);
        notif.setTitle("Booking Updated");
        notif.setBody("Your booking has been " + getFriendlyStatus(newStatus).toLowerCase() + ".");
        notif.setRead(false);
        notif.setTimestamp(Timestamp.now());

        db.collection("notifications").add(notif);
    }

    private void notifyStatusChange(String bookingId, String newStatus) {
        if (isInitialLoad || getContext() == null) return;

        String title = "Booking Update";
        String message = "Your booking status has changed to: " + getFriendlyStatus(newStatus);
        Uri alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);

        // Force manual sound play to guarantee it triggers
        try {
            Ringtone r = RingtoneManager.getRingtone(getContext(), alarmSound);
            r.play();
        } catch (Exception e) {
            Log.e(TAG, "Error playing sound manually", e);
        }

        NotificationCompat.Builder builder = new NotificationCompat.Builder(requireContext(), CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(message)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setSound(alarmSound)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setAutoCancel(true);

        NotificationManager notificationManager = (NotificationManager) requireContext().getSystemService(Context.NOTIFICATION_SERVICE);
        if (notificationManager != null) {
            notificationManager.notify(bookingId.hashCode(), builder.build());
        }

        try {
            View exploreView = getActivity().findViewById(R.id.viewNotificationBadgeTop);
            if (exploreView != null) exploreView.setVisibility(View.VISIBLE);
        } catch (Exception ignored) {}
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager notificationManager = requireContext().getSystemService(NotificationManager.class);
            if (notificationManager == null) return;

            CharSequence name = "Booking Status Updates";
            String description = "Alerts for when your booking is approved or updated";
            int importance = NotificationManager.IMPORTANCE_HIGH;
            
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, name, importance);
            channel.setDescription(description);
            channel.enableVibration(true);
            
            // Explicitly set sound and audio attributes for the channel
            Uri alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
            AudioAttributes audioAttributes = new AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .build();
            channel.setSound(alarmSound, audioAttributes);
            
            notificationManager.createNotificationChannel(channel);
        }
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

    private String mapFilterToStatus(String filter) {
        switch (filter) {
            case "For Approval": return FirebaseConstants.BOOKING_REQUESTED;
            case "To Pay": return FirebaseConstants.BOOKING_PENDING_PAYMENT;
            case "Booked": return FirebaseConstants.BOOKING_CONFIRMED;
            case "Finished": return FirebaseConstants.BOOKING_COMPLETED;
            case "Cancelled": return FirebaseConstants.BOOKING_CANCELLED;
            default: return null;
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (bookingsListener != null) {
            bookingsListener.remove();
        }
    }
}
