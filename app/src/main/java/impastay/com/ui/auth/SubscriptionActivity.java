package impastay.com.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import impastay.com.R;
import impastay.com.core.constants.FirestoreContract;
import java.util.HashMap;
import java.util.Map;

public class SubscriptionActivity extends AppCompatActivity {

    private MaterialCardView cardBasic, cardPlus, cardPro;
    private Button btnContinue;
    private String selectedPlan = "Basic";
    private FirebaseFirestore db;
    private String userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_subscription);

        db = FirebaseFirestore.getInstance();
        userId = FirebaseAuth.getInstance().getUid();

        cardBasic = findViewById(R.id.cardBasic);
        cardPlus = findViewById(R.id.cardPlus);
        cardPro = findViewById(R.id.cardPro);
        btnContinue = findViewById(R.id.btnContinue);

        setupPlanSelection();

        btnContinue.setOnClickListener(v -> saveSubscriptionAndProceed());
    }

    private void setupPlanSelection() {
        cardBasic.setOnClickListener(v -> selectPlan("Basic", cardBasic));
        cardPlus.setOnClickListener(v -> selectPlan("Plus", cardPlus));
        cardPro.setOnClickListener(v -> selectPlan("Pro", cardPro));
    }

    private void selectPlan(String plan, MaterialCardView selectedCard) {
        selectedPlan = plan;
        
        // Reset all
        resetCard(cardBasic);
        resetCard(cardPlus);
        resetCard(cardPro);

        // Highlight selected
        selectedCard.setStrokeColor(getResources().getColor(android.R.color.holo_red_light)); // Use a proper color resource
        selectedCard.setStrokeWidth(dpToPx(2));
        selectedCard.setCardElevation(dpToPx(4));
    }

    private void resetCard(MaterialCardView card) {
        card.setStrokeColor(getResources().getColor(android.R.color.darker_gray));
        card.setStrokeWidth(dpToPx(1));
        card.setCardElevation(0);
    }

    private void saveSubscriptionAndProceed() {
        if (userId == null) return;

        Map<String, Object> updates = new HashMap<>();
        updates.put("subscriptionPlan", selectedPlan);
        updates.put("subscriptionStatus", "Active");
        // Set expiry to 30 days from now for Plus/Pro, or far future for Basic
        long expiry = System.currentTimeMillis() + (30L * 24 * 60 * 60 * 1000);
        updates.put("subscriptionExpiry", expiry);

        db.collection(FirestoreContract.COLLECTION_USERS).document(userId)
            .update(updates)
            .addOnSuccessListener(aVoid -> {
                startActivity(new Intent(SubscriptionActivity.this, BusinessProfileActivity.class));
                finish();
            })
            .addOnFailureListener(e -> {
                Toast.makeText(this, "Failed to save plan: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            });
    }

    private int dpToPx(int dp) {
        return (int) (dp * getResources().getDisplayMetrics().density);
    }
}
