package com.example.tenant;

import android.app.Application;
import android.util.Log;

import com.example.tenant.utils.CloudinaryManager;
import com.google.firebase.FirebaseApp;
import com.google.firebase.appcheck.FirebaseAppCheck;
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory;
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreSettings;
import com.google.firebase.firestore.PersistentCacheSettings;

public class TenantApp extends Application {
    private static final String TAG = "TenantApp";

    @Override
    public void onCreate() {
        super.onCreate();

        // 1. Initialize Cloudinary
        CloudinaryManager.init(this);

        // 2. Initialize Firebase and App Check
        try {
            FirebaseApp.initializeApp(this);
            FirebaseAppCheck firebaseAppCheck = FirebaseAppCheck.getInstance();
            
            // Use Debug provider for development to avoid DEVELOPER_ERROR
            // Note: In development, check logcat for the "App Check debug token" 
            // and add it to the Firebase Console.
            if (BuildConfig.DEBUG) {
                firebaseAppCheck.installAppCheckProviderFactory(
                        DebugAppCheckProviderFactory.getInstance());
                Log.d(TAG, "Firebase App Check: Debug Provider installed.");
            } else {
                firebaseAppCheck.installAppCheckProviderFactory(
                        PlayIntegrityAppCheckProviderFactory.getInstance());
            }
        } catch (Exception e) {
            Log.e(TAG, "Error initializing Firebase App Check: " + e.getMessage());
        }

        // 3. Configure Firestore for Resilience
        try {
            FirebaseFirestore db = FirebaseFirestore.getInstance();
            
            // Local persistence ensures data loads even if Google Services connection is shaky
            FirebaseFirestoreSettings settings = new FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                    .build();
            
            db.setFirestoreSettings(settings);
            Log.d(TAG, "Firestore configured with Offline Persistence.");
        } catch (Exception e) {
            Log.e(TAG, "Error setting Firestore settings (likely already initialized): " + e.getMessage());
        }
    }
}
