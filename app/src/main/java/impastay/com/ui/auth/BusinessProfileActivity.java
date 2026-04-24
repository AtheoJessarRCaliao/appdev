package impastay.com.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import impastay.com.MainActivity;
import impastay.com.R;
import impastay.com.core.constants.FirestoreContract;
import java.util.HashMap;
import java.util.Map;

public class BusinessProfileActivity extends AppCompatActivity {

    private TextInputEditText etBusinessName, etAddress, etContactPerson, etPhone;
    private Button btnSave;
    private View btnBack;
    private ProgressBar progressBar;
    private FirebaseFirestore db;
    private String userId;
    private boolean isFirstTimeSetup = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_business_profile);

        db = FirebaseFirestore.getInstance();
        userId = FirebaseAuth.getInstance().getUid();

        btnBack = findViewById(R.id.btnBack);
        etBusinessName = findViewById(R.id.etBusinessName);
        etAddress = findViewById(R.id.etAddress);
        etContactPerson = findViewById(R.id.etContactPerson);
        etPhone = findViewById(R.id.etPhone);
        btnSave = findViewById(R.id.btnSaveProfile);
        progressBar = findViewById(R.id.progressBar);

        // Navigation back logic
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }

        if (userId != null) {
            loadExistingProfile();
        }

        btnSave.setOnClickListener(v -> saveProfileAndFinish());
    }

    private void loadExistingProfile() {
        if (progressBar != null) progressBar.setVisibility(View.VISIBLE);
        db.collection(FirestoreContract.COLLECTION_USERS).document(userId).get()
            .addOnSuccessListener(documentSnapshot -> {
                if (progressBar != null) progressBar.setVisibility(View.GONE);
                if (documentSnapshot.exists()) {
                    String bName = documentSnapshot.getString("businessName");
                    
                    // If business name exists, we are in UPDATE mode
                    if (bName != null && !bName.isEmpty()) {
                        isFirstTimeSetup = false;
                        btnSave.setText("Update Workspace Details");
                        
                        etBusinessName.setText(bName);
                        etAddress.setText(documentSnapshot.getString("businessAddress"));
                        etContactPerson.setText(documentSnapshot.getString("contactPerson"));
                        etPhone.setText(documentSnapshot.getString("phone"));
                    }
                }
            })
            .addOnFailureListener(e -> {
                if (progressBar != null) progressBar.setVisibility(View.GONE);
            });
    }

    private void saveProfileAndFinish() {
        if (userId == null) return;

        String businessName = etBusinessName.getText() != null ? etBusinessName.getText().toString().trim() : "";
        String businessAddress = etAddress.getText() != null ? etAddress.getText().toString().trim() : "";
        String contactPerson = etContactPerson.getText() != null ? etContactPerson.getText().toString().trim() : "";
        String phone = etPhone.getText() != null ? etPhone.getText().toString().trim() : "";

        if (TextUtils.isEmpty(businessName)) {
            etBusinessName.setError("Business name is required");
            return;
        }

        Map<String, Object> updates = new HashMap<>();
        updates.put("businessName", businessName);
        updates.put("businessAddress", businessAddress);
        updates.put("contactPerson", contactPerson);
        updates.put("phone", phone);

        btnSave.setEnabled(false);
        if (progressBar != null) progressBar.setVisibility(View.VISIBLE);
        
        // Use set with merge to ensure it works even if fields don't exist yet
        db.collection(FirestoreContract.COLLECTION_USERS).document(userId)
            .set(updates, SetOptions.merge())
            .addOnSuccessListener(aVoid -> {
                if (progressBar != null) progressBar.setVisibility(View.GONE);
                Toast.makeText(this, "Profile updated successfully!", Toast.LENGTH_SHORT).show();
                
                if (isFirstTimeSetup) {
                    // Navigate to Main if this was part of registration
                    startActivity(new Intent(BusinessProfileActivity.this, MainActivity.class));
                    finishAffinity();
                } else {
                    // Go back if it was an update from Settings
                    finish();
                }
            })
            .addOnFailureListener(e -> {
                btnSave.setEnabled(true);
                if (progressBar != null) progressBar.setVisibility(View.GONE);
                Toast.makeText(this, "Failed to update profile: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            });
    }
}
