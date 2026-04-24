package impastay.com.ui.chat;

import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import impastay.com.R;
import impastay.com.core.constants.FirestoreContract;
import impastay.com.core.models.Payout;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class RevenuePayoutsActivity extends AppCompatActivity {

    private static final String TAG = "RevenuePayoutsActivity";
    private TextView tvAvailableBalance;
    private RecyclerView rvRevenuePayouts;
    private View layoutEmpty;
    private FirebaseFirestore db;
    private String ownerId;
    private TransactionAdapter adapter;
    private List<Object> transactionList = new ArrayList<>();
    private NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(new Locale("en", "PH"));
    private boolean showingRevenue = true;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_revenue_payouts);

        db = FirebaseFirestore.getInstance();
        ownerId = FirebaseAuth.getInstance().getUid();

        tvAvailableBalance = findViewById(R.id.tvAvailableBalance);
        rvRevenuePayouts = findViewById(R.id.rvRevenuePayouts);
        layoutEmpty = findViewById(R.id.layoutEmpty);
        MaterialButtonToggleGroup toggleGroup = findViewById(R.id.toggleGroupRevenue);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnRequestPayout).setOnClickListener(v -> {
            Toast.makeText(this, "Payout request feature coming soon!", Toast.LENGTH_SHORT).show();
        });

        adapter = new TransactionAdapter(transactionList);
        rvRevenuePayouts.setLayoutManager(new LinearLayoutManager(this));
        rvRevenuePayouts.setAdapter(adapter);

        toggleGroup.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                showingRevenue = (checkedId == R.id.btnRevenueHistory);
                loadData();
            }
        });

        loadBalance();
        loadData();
    }

    private void loadBalance() {
        if (ownerId == null) return;
        db.collection("owners").document(ownerId).addSnapshotListener((doc, e) -> {
            if (doc != null && doc.exists()) {
                Double balance = doc.getDouble("availableBalance");
                if (balance != null) {
                    tvAvailableBalance.setText(currencyFormat.format(balance));
                }
            }
        });
    }

    private void loadData() {
        if (ownerId == null) return;
        
        transactionList.clear();
        adapter.notifyDataSetChanged();
        
        if (showingRevenue) {
            db.collection(FirestoreContract.COLLECTION_BOOKINGS)
                .whereEqualTo(FirestoreContract.FIELD_OWNER_ID, ownerId)
                .orderBy(FirestoreContract.FIELD_CREATED_AT, Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    for (DocumentSnapshot doc : queryDocumentSnapshots) {
                        String status = doc.getString("status");
                        if ("CONFIRMED".equals(status) || "COMPLETED".equals(status) || "CHECKED_IN".equals(status)) {
                            transactionList.add(doc);
                        }
                    }
                    updateUI();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error loading revenue: " + e.getMessage());
                    updateUI();
                });
        } else {
            db.collection("payouts")
                .whereEqualTo("ownerId", ownerId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    transactionList.addAll(queryDocumentSnapshots.toObjects(Payout.class));
                    updateUI();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error loading payouts: " + e.getMessage());
                    updateUI();
                });
        }
    }

    private void updateUI() {
        if (transactionList.isEmpty()) {
            layoutEmpty.setVisibility(View.VISIBLE);
            rvRevenuePayouts.setVisibility(View.GONE);
        } else {
            layoutEmpty.setVisibility(View.GONE);
            rvRevenuePayouts.setVisibility(View.VISIBLE);
            adapter.notifyDataSetChanged();
        }
    }

    private class TransactionAdapter extends RecyclerView.Adapter<TransactionAdapter.ViewHolder> {
        private List<Object> items;
        private SimpleDateFormat dateFormat = new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault());

        TransactionAdapter(List<Object> items) { this.items = items; }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_conversation, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Object item = items.get(position);
            if (item instanceof DocumentSnapshot) {
                // Revenue from Booking
                DocumentSnapshot doc = (DocumentSnapshot) item;
                holder.tvTitle.setText(doc.getString("unitTitle"));
                Double amount = doc.getDouble("totalAmount");
                if (amount == null) amount = doc.getDouble("amount");
                holder.tvAmount.setText("+ " + currencyFormat.format(amount != null ? amount : 0));
                holder.tvAmount.setTextColor(Color.parseColor("#4CAF50"));
                Date date = doc.getDate("createdAt");
                holder.tvSubtitle.setText("Guest: " + doc.getString("tenantName") + " • " + (date != null ? dateFormat.format(date) : ""));
            } else if (item instanceof Payout) {
                // Payout Record
                Payout p = (Payout) item;
                holder.tvTitle.setText("Payout to " + p.paymentMethod);
                holder.tvAmount.setText("- " + currencyFormat.format(p.amount));
                holder.tvAmount.setTextColor(Color.parseColor("#D32F2F"));
                holder.tvSubtitle.setText(p.status + " • Ref: " + (p.referenceNumber != null ? p.referenceNumber : "Pending"));
            }
        }

        @Override
        public int getItemCount() { return items.size(); }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvTitle, tvSubtitle, tvAmount;
            ViewHolder(View v) {
                super(v);
                tvTitle = v.findViewById(R.id.tvParticipantName);
                tvSubtitle = v.findViewById(R.id.tvLastMessage);
                tvAmount = new TextView(v.getContext());
                
                // Fix: Cast v to ViewGroup to access getChildAt and addView
                if (v instanceof ViewGroup && ((ViewGroup) v).getChildCount() > 0) {
                    View container = ((ViewGroup) v).getChildAt(0);
                    if (container instanceof ViewGroup) {
                        ((ViewGroup) container).addView(tvAmount);
                    }
                }
                
                View profilePic = v.findViewById(R.id.ivParticipantProfile);
                if (profilePic != null) profilePic.setVisibility(View.GONE);
                
                tvAmount.setTextSize(16);
                tvAmount.setTypeface(null, android.graphics.Typeface.BOLD);
                
                // Fix: Use explicit package for LayoutParams to avoid name conflicts
                android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.setMargins(0, 0, 16, 0);
                tvAmount.setLayoutParams(lp);
            }
        }
    }
}
