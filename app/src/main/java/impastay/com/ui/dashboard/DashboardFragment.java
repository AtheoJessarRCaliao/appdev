package impastay.com.ui.dashboard;

import android.content.Intent;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.PagerSnapHelper;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import impastay.com.R;
import impastay.com.core.constants.FirestoreContract;
import impastay.com.core.models.Booking;
import impastay.com.core.models.RentalUnit;
import impastay.com.ui.chat.ConversationsActivity;
import impastay.com.ui.notifications.NotificationsActivity;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class DashboardFragment extends Fragment {

    private static final String TAG = "DashboardFragment";
    private TextView tvRevenue, tvOccupancy, tvAssetCount, tvPendingCount;
    private RecyclerView rvListings, rvBookings;
    private View cardPendingActions, cardSubscription;
    private View btnSeeAllListings, btnSeeAllBookings, btnMessages, btnNotifications;
    private View viewMessageBadge, viewNotificationBadge;
    private FirebaseFirestore db;
    private String ownerId;
    private ListenerRegistration revenueListener, listingListener, bookingListener, assetListener, pendingListener, messageBadgeListener;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_dashboard, container, false);

        db = FirebaseFirestore.getInstance();
        ownerId = FirebaseAuth.getInstance().getUid();

        tvRevenue = view.findViewById(R.id.tvRevenue);
        tvOccupancy = view.findViewById(R.id.tvOccupancy);
        tvAssetCount = view.findViewById(R.id.tvAssetCount);
        tvPendingCount = view.findViewById(R.id.tvPendingCount);
        cardPendingActions = view.findViewById(R.id.cardPendingActions);
        cardSubscription = view.findViewById(R.id.cardSubscription);
        
        viewMessageBadge = view.findViewById(R.id.viewMessageBadge);
        viewNotificationBadge = view.findViewById(R.id.viewNotificationBadge);
        
        rvListings = view.findViewById(R.id.rvListingsPreview);
        rvBookings = view.findViewById(R.id.rvBookingsPreview);
        
        btnSeeAllListings = view.findViewById(R.id.btnSeeAllListings);
        btnSeeAllBookings = view.findViewById(R.id.btnSeeAllBookings);
        btnMessages = view.findViewById(R.id.btnMessages);
        btnNotifications = view.findViewById(R.id.btnNotifications);

        setupClickListeners();
        setupRecyclerViews();
        
        loadRealtimeData();
        listenForNewMessages();
        
        return view;
    }

    private void setupClickListeners() {
        btnMessages.setOnClickListener(v -> {
            viewMessageBadge.setVisibility(View.GONE);
            Intent intent = new Intent(requireContext(), ConversationsActivity.class);
            startActivity(intent);
        });

        btnNotifications.setOnClickListener(v -> {
            viewNotificationBadge.setVisibility(View.GONE);
            Intent intent = new Intent(requireContext(), NotificationsActivity.class);
            startActivity(intent);
        });
    }

    private void listenForNewMessages() {
        if (ownerId == null) return;

        // Listen for all conversations where I am a participant
        // In a real app, you'd track 'unreadCount' or 'lastRead' per participant in the conversation doc
        messageBadgeListener = db.collection(FirestoreContract.COLLECTION_CONVERSATIONS)
            .whereArrayContains("participants", ownerId)
            .addSnapshotListener((value, error) -> {
                if (value != null && !value.isEmpty()) {
                    boolean hasNewMessage = false;
                    for (DocumentSnapshot doc : value.getDocuments()) {
                        String lastSenderId = doc.getString("lastSenderId");
                        // If I wasn't the last sender, it's likely a new message for me
                        if (lastSenderId != null && !lastSenderId.equals(ownerId)) {
                            hasNewMessage = true;
                            break;
                        }
                    }
                    
                    if (hasNewMessage && viewMessageBadge.getVisibility() == View.GONE) {
                        viewMessageBadge.setVisibility(View.VISIBLE);
                        playNotificationSound();
                    }
                }
            });
    }

    private void playNotificationSound() {
        try {
            Uri notification = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
            Ringtone r = RingtoneManager.getRingtone(requireContext(), notification);
            r.play();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void setupRecyclerViews() {
        rvListings.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
        rvBookings.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
        PagerSnapHelper snapHelper = new PagerSnapHelper();
        snapHelper.attachToRecyclerView(rvBookings);
        rvListings.setNestedScrollingEnabled(false);
        rvBookings.setNestedScrollingEnabled(false);
    }

    private void loadRealtimeData() {
        if (ownerId == null) return;

        revenueListener = db.collection(FirestoreContract.COLLECTION_BOOKINGS)
            .whereEqualTo(FirestoreContract.FIELD_OWNER_ID, ownerId)
            .addSnapshotListener((value, error) -> {
                if (value != null) {
                    double totalRevenue = 0;
                    int customerVolume = 0;
                    for (DocumentSnapshot doc : value.getDocuments()) {
                        Booking b = doc.toObject(Booking.class);
                        if (b != null) {
                            String status = b.status != null ? b.status.toUpperCase() : "";
                            if (status.equals("CONFIRMED") || status.equals("CHECKED_IN") || 
                                status.equals("COMPLETED") || status.equals("CHECKED_OUT") || status.equals("APPROVED")) {
                                totalRevenue += b.getResolvedAmount();
                                customerVolume += (b.occupants > 0 ? b.occupants : 1);
                            }
                        }
                    }
                    tvRevenue.setText("₱" + String.format(Locale.getDefault(), "%,.2f", totalRevenue));
                    tvOccupancy.setText(String.valueOf(customerVolume));
                }
            });

        listingListener = db.collection(FirestoreContract.COLLECTION_UNITS)
            .whereEqualTo(FirestoreContract.FIELD_OWNER_ID, ownerId)
            .limit(5)
            .addSnapshotListener((value, error) -> {
                if (value != null) {
                    List<RentalUnit> units = value.toObjects(RentalUnit.class);
                    rvListings.setAdapter(new ListingPreviewAdapter(units));
                }
            });

        bookingListener = db.collection(FirestoreContract.COLLECTION_BOOKINGS)
            .whereEqualTo(FirestoreContract.FIELD_OWNER_ID, ownerId)
            .orderBy(FirestoreContract.FIELD_CREATED_AT, Query.Direction.DESCENDING)
            .addSnapshotListener((value, error) -> {
                if (value != null) {
                    List<Booking> bookings = value.toObjects(Booking.class);
                    rvBookings.setAdapter(new BookingPreviewAdapter(bookings));
                }
            });

        assetListener = db.collection(FirestoreContract.COLLECTION_UNITS)
            .whereEqualTo(FirestoreContract.FIELD_OWNER_ID, ownerId)
            .addSnapshotListener((value, error) -> {
                if (value != null) {
                    int count = value.size();
                    tvAssetCount.setText(count + (count == 1 ? " Unit" : " Units"));
                }
            });

        pendingListener = db.collection(FirestoreContract.COLLECTION_BOOKINGS)
            .whereEqualTo(FirestoreContract.FIELD_OWNER_ID, ownerId)
            .whereEqualTo(FirestoreContract.FIELD_STATUS, FirestoreContract.STATUS_BOOKING_PENDING)
            .addSnapshotListener((value, error) -> {
                if (value != null) {
                    int count = value.size();
                    if (count > 0) {
                        cardPendingActions.setVisibility(View.VISIBLE);
                        tvPendingCount.setText(count + " pending reviews");
                        viewNotificationBadge.setVisibility(View.VISIBLE);
                    } else {
                        cardPendingActions.setVisibility(View.GONE);
                    }
                }
            });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (revenueListener != null) revenueListener.remove();
        if (listingListener != null) listingListener.remove();
        if (bookingListener != null) bookingListener.remove();
        if (assetListener != null) assetListener.remove();
        if (pendingListener != null) pendingListener.remove();
        if (messageBadgeListener != null) messageBadgeListener.remove();
    }
}
