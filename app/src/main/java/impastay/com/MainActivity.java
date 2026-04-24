package impastay.com;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import com.airbnb.lottie.LottieAnimationView;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentChange;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.messaging.FirebaseMessaging;
import impastay.com.core.constants.FirestoreContract;
import impastay.com.core.models.Booking;
import impastay.com.core.utils.NotificationHelper;
import impastay.com.ui.auth.LoginActivity;
import impastay.com.ui.bookings.BookingsFragment;
import impastay.com.ui.dashboard.AnalyticsFragment;
import impastay.com.ui.dashboard.DashboardFragment;
import impastay.com.ui.listings.ListingsFragment;
import impastay.com.ui.settings.SettingsFragment;

public class MainActivity extends AppCompatActivity {

    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (!isGranted) {
                    Toast.makeText(this, "Notification permission denied. You won't receive booking alerts.", Toast.LENGTH_LONG).show();
                }
            });

    private ListenerRegistration globalBookingListener;
    private boolean isInitialLoad = true;
    private BottomNavigationView navView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                .setAppearanceLightStatusBars(true); 
        
        setContentView(R.layout.activity_main);

        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        askNotificationPermission();
        updateFcmToken(uid);
        setupGlobalBookingMonitor(uid);

        View mainView = findViewById(R.id.main_root);
        ViewCompat.setOnApplyWindowInsetsListener(mainView, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(0, 0, 0, 0); 
            return insets;
        });

        navView = findViewById(R.id.nav_view);
        LottieAnimationView lottieMenu = findViewById(R.id.lottieMenu);

        navView.setOnItemSelectedListener(item -> {
            Fragment selectedFragment = null;
            int itemId = item.getItemId();
            
            if (itemId == R.id.navigation_dashboard) {
                selectedFragment = new DashboardFragment();
            } else if (itemId == R.id.navigation_listings) {
                selectedFragment = new ListingsFragment();
            } else if (itemId == R.id.navigation_analytics) {
                selectedFragment = new AnalyticsFragment();
            } else if (itemId == R.id.navigation_bookings) {
                selectedFragment = new BookingsFragment();
            } else if (itemId == R.id.navigation_settings) {
                selectedFragment = new SettingsFragment();
            }

            if (selectedFragment != null) {
                getSupportFragmentManager().beginTransaction()
                        .replace(R.id.fragment_container, selectedFragment)
                        .commit();
                
                lottieMenu.playAnimation();
            }
            return true;
        });

        if (savedInstanceState == null) {
            // Check for navigation intent from notifications
            handleNavigationIntent(getIntent());
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleNavigationIntent(intent);
    }

    private void handleNavigationIntent(Intent intent) {
        if (intent != null && intent.hasExtra("navigate_to")) {
            String destination = intent.getStringExtra("navigate_to");
            if ("bookings".equals(destination)) {
                navView.setSelectedItemId(R.id.navigation_bookings);
                return;
            } else if ("messages".equals(destination)) {
                // You can add logic here to open Dashboard or a specific tab if Messages is part of nav
                // For now, staying on Dashboard if not specified
            }
        }
        
        // Default startup
        if (getSupportFragmentManager().findFragmentById(R.id.fragment_container) == null) {
            navView.setSelectedItemId(R.id.navigation_dashboard);
        }
    }

    private void askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
                    PackageManager.PERMISSION_GRANTED) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
        }
    }

    private void updateFcmToken(String uid) {
        FirebaseMessaging.getInstance().getToken().addOnCompleteListener(task -> {
            if (task.isSuccessful() && task.getResult() != null) {
                FirebaseFirestore.getInstance().collection(FirestoreContract.COLLECTION_USERS)
                        .document(uid)
                        .update("fcmToken", task.getResult());
            }
        });
    }

    private void setupGlobalBookingMonitor(String uid) {
        globalBookingListener = FirebaseFirestore.getInstance().collection(FirestoreContract.COLLECTION_BOOKINGS)
                .whereEqualTo(FirestoreContract.FIELD_OWNER_ID, uid)
                .addSnapshotListener((value, error) -> {
                    if (value != null) {
                        for (DocumentChange dc : value.getDocumentChanges()) {
                            if (dc.getType() == DocumentChange.Type.ADDED && !isInitialLoad) {
                                Booking newBooking = dc.getDocument().toObject(Booking.class);
                                String guest = newBooking.getResolvedGuestName();
                                
                                NotificationHelper.showAndSaveNotification(this, 
                                        "New Booking Received!", 
                                        guest + " has just made a reservation.",
                                        "BOOKING_REQUEST",
                                        newBooking.id);
                            }
                        }
                        isInitialLoad = false;
                    }
                });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy() ;
        if (globalBookingListener != null) {
            globalBookingListener.remove();
        }
    }
}
