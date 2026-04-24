package impastay.com.ui.listings;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import impastay.com.R;
import impastay.com.core.constants.FirestoreContract;
import impastay.com.core.models.RentalUnit;
import java.util.List;

public class ListingsFragment extends Fragment implements ListingsAdapter.OnListingClickListener {

    private static final String TAG = "ListingsFragment";
    private RecyclerView rvListings;
    private ProgressBar progressBar;
    private View tvEmpty;
    private TextView tvTotalAssets, tvActiveAssets;
    private FirebaseFirestore db;
    private String ownerId;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_listings, container, false);

        db = FirebaseFirestore.getInstance();
        ownerId = FirebaseAuth.getInstance().getUid();

        rvListings = view.findViewById(R.id.rvListings);
        progressBar = view.findViewById(R.id.progressBar);
        tvEmpty = view.findViewById(R.id.tvEmpty);
        tvTotalAssets = view.findViewById(R.id.tvTotalAssets);
        tvActiveAssets = view.findViewById(R.id.tvActiveAssets);

        View btnHeaderAdd = view.findViewById(R.id.btnHeaderAddListing);
        if (btnHeaderAdd != null) {
            btnHeaderAdd.setOnClickListener(v -> {
                startActivity(new Intent(getActivity(), AddListingActivity.class));
            });
        }

        rvListings.setLayoutManager(new LinearLayoutManager(getContext()));
        loadListings();

        return view;
    }

    private void loadListings() {
        if (ownerId == null) return;
        
        progressBar.setVisibility(View.VISIBLE);
        
        db.collection(FirestoreContract.COLLECTION_UNITS)
                .whereEqualTo(FirestoreContract.FIELD_OWNER_ID, ownerId)
                .addSnapshotListener((value, error) -> {
                    if (getActivity() == null) return;
                    progressBar.setVisibility(View.GONE);
                    
                    if (error != null) {
                        Log.e(TAG, "Listen failed: " + error.getMessage());
                        return;
                    }

                    if (value != null) {
                        List<RentalUnit> units = value.toObjects(RentalUnit.class);
                        updateStats(units);
                        
                        if (units.isEmpty()) {
                            tvEmpty.setVisibility(View.VISIBLE);
                            rvListings.setVisibility(View.GONE);
                        } else {
                            tvEmpty.setVisibility(View.GONE);
                            rvListings.setVisibility(View.VISIBLE);
                            rvListings.setAdapter(new ListingsAdapter(units, this));
                        }
                    }
                });
    }

    private void updateStats(List<RentalUnit> units) {
        int total = units.size();
        int active = 0;
        for (RentalUnit unit : units) {
            if ("AVAILABLE".equalsIgnoreCase(unit.status)) {
                active++;
            }
        }
        
        if (tvTotalAssets != null) tvTotalAssets.setText(String.valueOf(total));
        if (tvActiveAssets != null) tvActiveAssets.setText(String.valueOf(active));
    }

    @Override
    public void onListingClick(RentalUnit unit) {
        Intent intent = new Intent(getActivity(), ListingDetailsActivity.class);
        intent.putExtra("listing_id", unit.id);
        startActivity(intent);
    }

    @Override
    public void onListingLongClick(RentalUnit unit) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Delete Listing")
                .setMessage("Are you sure you want to delete \"" + unit.title + "\"? This action cannot be undone.")
                .setPositiveButton("Delete", (dialog, which) -> deleteListing(unit))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void deleteListing(RentalUnit unit) {
        if (unit.id == null) return;

        db.collection(FirestoreContract.COLLECTION_UNITS).document(unit.id)
                .delete()
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(getContext(), "Listing deleted successfully", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(getContext(), "Error deleting listing: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }
}
