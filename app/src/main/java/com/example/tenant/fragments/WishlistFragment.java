package com.example.tenant.fragments;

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
import androidx.recyclerview.widget.RecyclerView;

import com.example.tenant.R;
import com.example.tenant.adapters.UnitAdapter;
import com.example.tenant.models.RentalUnit;
import com.example.tenant.utils.FirebaseConstants;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class WishlistFragment extends Fragment {

    private static final String TAG = "WishlistFragment";
    private RecyclerView rvWishlist;
    private UnitAdapter adapter;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private TextView tvEmpty;
    private List<RentalUnit> favoriteUnits = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_wishlist, container, false);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        rvWishlist = view.findViewById(R.id.rvWishlist);
        tvEmpty = view.findViewById(R.id.tvEmptyWishlist);

        setupRecyclerView();
        listenToUserFavorites();

        return view;
    }

    private void setupRecyclerView() {
        adapter = new UnitAdapter(new ArrayList<>());
        rvWishlist.setLayoutManager(new LinearLayoutManager(getContext()));
        rvWishlist.setAdapter(adapter);
    }

    private void listenToUserFavorites() {
        String uid = mAuth.getUid();
        if (uid == null) return;

        db.collection(FirebaseConstants.COL_USERS).document(uid)
                .addSnapshotListener((value, error) -> {
                    if (value != null && value.exists()) {
                        List<String> favoriteIds = (List<String>) value.get("favorites");
                        if (favoriteIds == null || favoriteIds.isEmpty()) {
                            favoriteUnits.clear();
                            updateUI();
                        } else {
                            fetchUnitsByIds(favoriteIds);
                        }
                    }
                });
    }

    private void fetchUnitsByIds(List<String> ids) {
        db.collection(FirebaseConstants.COL_UNITS)
                .whereIn("__name__", ids)
                .addSnapshotListener((value, error) -> {
                    if (error != null) {
                        Log.e(TAG, "Error fetching favorite units", error);
                        return;
                    }
                    if (value != null) {
                        List<RentalUnit> units = new ArrayList<>();
                        for (DocumentSnapshot doc : value.getDocuments()) {
                            RentalUnit unit = doc.toObject(RentalUnit.class);
                            if (unit != null) {
                                unit.setUnitId(doc.getId());
                                // Deep Discovery: scan the raw data for images
                                unit.discoverImages(doc.getData());
                                units.add(unit);
                            }
                        }
                        favoriteUnits = units;
                        updateUI();
                    }
                });
    }

    private void updateUI() {
        adapter.updateList(favoriteUnits);
        tvEmpty.setVisibility(favoriteUnits.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
