package com.example.tenant;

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
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.NotificationCompat;
import androidx.fragment.app.Fragment;

import com.example.tenant.fragments.BookingsFragment;
import com.example.tenant.fragments.ExploreFragment;
import com.example.tenant.fragments.MessagesFragment;
import com.example.tenant.fragments.ProfileFragment;
import com.example.tenant.fragments.WishlistFragment;
import com.example.tenant.utils.FirebaseConstants;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentChange;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.HashMap;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";
    private static final String CHANNEL_ID = "global_booking_channel";
    private BottomNavigationView bottomNav;
    private FirebaseFirestore db;
    private ListenerRegistration statusListener;
    private final Map<String, String> statusCache = new HashMap<>();
    private boolean isInitialLoad = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        db = FirebaseFirestore.getInstance();
        bottomNav = findViewById(R.id.bottom_navigation);
        
        createNotificationChannel();
        startGlobalStatusListener();

        bottomNav.setOnItemSelectedListener(item -> {
            Fragment selectedFragment = null;
            int itemId = item.getItemId();

            if (itemId == R.id.nav_explore) {
                selectedFragment = new ExploreFragment();
            } else if (itemId == R.id.nav_wishlist) {
                selectedFragment = new WishlistFragment();
            } else if (itemId == R.id.nav_bookings) {
                selectedFragment = new BookingsFragment();
            } else if (itemId == R.id.nav_messages) {
                selectedFragment = new MessagesFragment();
            } else if (itemId == R.id.nav_profile) {
                selectedFragment = new ProfileFragment();
            }

            if (selectedFragment != null) {
                getSupportFragmentManager().beginTransaction()
                        .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
                        .replace(R.id.nav_host_fragment, selectedFragment)
                        .commit();
            }
            return true;
        });

        if (getIntent().hasExtra("TARGET_NAV")) {
            bottomNav.setSelectedItemId(getIntent().getIntExtra("TARGET_NAV", R.id.nav_explore));
        } else if (savedInstanceState == null) {
            bottomNav.setSelectedItemId(R.id.nav_explore);
        }
    }

    private void startGlobalStatusListener() {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) return;

        statusListener = db.collection(FirebaseConstants.COL_BOOKINGS)
                .whereEqualTo("tenantId", uid)
                .addSnapshotListener((value, error) -> {
                    if (error != null) return;
                    if (value != null) {
                        for (DocumentChange dc : value.getDocumentChanges()) {
                            String id = dc.getDocument().getId();
                            String status = dc.getDocument().getString("status");

                            if (dc.getType() == DocumentChange.Type.MODIFIED) {
                                String oldStatus = statusCache.get(id);
                                if (oldStatus != null && !oldStatus.equals(status)) {
                                    triggerNotification(status);
                                }
                            }
                            statusCache.put(id, status);
                        }
                        isInitialLoad = false;
                    }
                });
    }

    private void triggerNotification(String status) {
        if (isInitialLoad) return;

        Uri soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
        
        // 1. Play Sound
        try {
            Ringtone r = RingtoneManager.getRingtone(getApplicationContext(), soundUri);
            r.play();
        } catch (Exception e) {
            Log.e(TAG, "Sound error", e);
        }

        // 2. Show System Notification
        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("Booking Update")
                .setContentText("Your booking is now " + getFriendlyStatus(status))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setSound(soundUri)
                .setAutoCancel(true);

        NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) {
            manager.notify((int) System.currentTimeMillis(), builder.build());
        }

        // 3. Trigger Dashboard Badge
        updateDashboardBadge();
    }

    private void updateDashboardBadge() {
        try {
            View badge = findViewById(R.id.viewNotificationBadgeTop);
            if (badge != null) badge.setVisibility(View.VISIBLE);
        } catch (Exception ignored) {}
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager manager = getSystemService(NotificationManager.class);
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, "Booking Alerts", NotificationManager.IMPORTANCE_HIGH);
            channel.setDescription("Notifications for booking approvals");
            channel.enableVibration(true);
            
            AudioAttributes attrs = new AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .build();
            channel.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION), attrs);
            
            if (manager != null) manager.createNotificationChannel(channel);
        }
    }

    private String getFriendlyStatus(String status) {
        if (status == null) return "Updated";
        switch (status) {
            case FirebaseConstants.BOOKING_CONFIRMED: return "Approved/Confirmed";
            case FirebaseConstants.BOOKING_PENDING_PAYMENT: return "Awaiting Payment";
            case FirebaseConstants.BOOKING_CANCELLED: return "Cancelled";
            case FirebaseConstants.BOOKING_COMPLETED: return "Verified/Finished";
            default: return status.toLowerCase().replace("_", " ");
        }
    }

    public void setBottomNavVisibility(boolean visible) {
        if (bottomNav != null) {
            bottomNav.setVisibility(visible ? View.VISIBLE : View.GONE);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (statusListener != null) statusListener.remove();
    }
}
