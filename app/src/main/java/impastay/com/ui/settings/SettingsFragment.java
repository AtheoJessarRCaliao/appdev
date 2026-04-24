package impastay.com.ui.settings;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import impastay.com.R;
import impastay.com.core.constants.FirestoreContract;
import impastay.com.ui.auth.BusinessProfileActivity;
import impastay.com.ui.auth.LoginActivity;
import impastay.com.ui.chat.RevenuePayoutsActivity;

public class SettingsFragment extends Fragment {

    private TextView tvUserName, tvUserPlan;
    private FirebaseFirestore db;
    private String userId;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_settings, container, false);

        db = FirebaseFirestore.getInstance();
        userId = FirebaseAuth.getInstance().getUid();

        tvUserName = view.findViewById(R.id.tvUserName);
        tvUserPlan = view.findViewById(R.id.tvUserPlan);
        
        View btnManageBilling = view.findViewById(R.id.btnManageBilling);
        View btnBusinessProfile = view.findViewById(R.id.btnBusinessProfile);
        View btnBillingHistory = view.findViewById(R.id.btnBillingHistory);
        View btnLogout = view.findViewById(R.id.btnLogout);

        loadUserData();

        // Removed navigation to SubscriptionActivity (Choose your Plan Dialog/Activity)
        btnManageBilling.setOnClickListener(v -> {
            // Plan selection action removed
        });
        
        btnBillingHistory.setOnClickListener(v -> {
            startActivity(new Intent(getActivity(), RevenuePayoutsActivity.class));
        });
        
        btnBusinessProfile.setOnClickListener(v -> {
            startActivity(new Intent(getActivity(), BusinessProfileActivity.class));
        });

        btnLogout.setOnClickListener(v -> {
            FirebaseAuth.getInstance().signOut();
            Intent intent = new Intent(getActivity(), LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        });

        return view;
    }

    private void loadUserData() {
        if (userId == null) return;
        
        db.collection(FirestoreContract.COLLECTION_USERS).document(userId)
            .addSnapshotListener((documentSnapshot, e) -> {
                if (documentSnapshot != null && documentSnapshot.exists()) {
                    String name = documentSnapshot.getString("name");
                    String plan = documentSnapshot.getString("subscriptionPlan");
                    
                    if (name != null) tvUserName.setText(name);
                    
                    if (plan != null) {
                        tvUserPlan.setText(plan + " Member");
                    } else {
                        tvUserPlan.setText("Standard Plan");
                    }
                }
            });
    }
}
