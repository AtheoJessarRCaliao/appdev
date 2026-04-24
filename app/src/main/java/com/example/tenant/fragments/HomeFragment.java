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
import com.example.tenant.adapters.MaintenanceAdapter;
import com.example.tenant.adapters.UnitAdapter;
import com.example.tenant.models.RentalUnit;
import com.example.tenant.models.User;
import com.example.tenant.utils.FirebaseConstants;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class HomeFragment extends Fragment {

    private static final String TAG = "HomeFragment";
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private TextView tvWelcome, tvMaintenanceHeader, tvSeeAllUnits;
    private RecyclerView rvAvailableUnits, rvRecentMaintenance;
    private UnitAdapter unitAdapter;
    private MaintenanceAdapter maintenanceAdapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        tvWelcome = view.findViewById(R.id.tvWelcome);
        tvMaintenanceHeader = view.findViewById(R.id.tvMaintenanceHeader);
        rvAvailableUnits = view.findViewById(R.id.rvAvailableUnits);
        rvRecentMaintenance = view.findViewById(R.id.rvRecentMaintenance);
        
        // Let's assume you'll add this ID to your layout for better navigation
        tvSeeAllUnits = view.findViewById(R.id.tvSeeAllUnits);

        setupRecyclerViews();
        fetchDashboardData();
        fetchAvailableUnits();
        fetchRecentMaintenance();
        setupClickListeners();

        return view;
    }

    private void setupRecyclerViews() {
        // Units
        unitAdapter = new UnitAdapter(new ArrayList<>());
        rvAvailableUnits.setLayoutManager(new LinearLayoutManager(getContext()));
        rvAvailableUnits.setAdapter(unitAdapter);

        // Maintenance
        maintenanceAdapter = new MaintenanceAdapter(new ArrayList<>());
        rvRecentMaintenance.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
        rvRecentMaintenance.setAdapter(maintenanceAdapter);
    }

    private void setupClickListeners() {
        if (tvSeeAllUnits != null) {
            tvSeeAllUnits.setOnClickListener(v -> {
                // Navigate to Explore tab in MainActivity
                if (getActivity() != null) {
                    BottomNavigationView navView = getActivity().findViewById(R.id.bottom_navigation);
                    if (navView != null) {
                        navView.setSelectedItemId(R.id.nav_explore);
                    }
                }
            });
        }
    }

    private void fetchDashboardData() {
        String uid = mAuth.getUid();
        if (uid == null) return;

        db.collection(FirebaseConstants.COL_USERS).document(uid)
                .addSnapshotListener((value, error) -> {
                    if (error != null) {
                        Log.e(TAG, "User listen failed", error);
                        return;
                    }
                    if (value != null && value.exists()) {
                        User user = value.toObject(User.class);
                        if (user != null && isAdded()) {
                            String displayName = "Tenant";
                            if (user.getFullName() != null && !user.getFullName().isEmpty()) {
                                displayName = user.getFullName().split(" ")[0];
                            }
                            tvWelcome.setText(String.format("Welcome Home, %s", displayName));
                        }
                    }
                });
    }

    private void fetchAvailableUnits() {
        db.collection(FirebaseConstants.COL_UNITS)
                .whereEqualTo("status", FirebaseConstants.STATUS_AVAILABLE)
                .limit(5)
                .addSnapshotListener((value, error) -> {
                    if (error != null) return;
                    if (value != null) {
                        List<RentalUnit> units = value.toObjects(RentalUnit.class);
                        unitAdapter.updateList(units);
                    }
                });
    }

    private void fetchRecentMaintenance() {
        String uid = mAuth.getUid();
        if (uid == null) return;

        // Note: You should eventually add "maintenance_requests" to FirebaseConstants
        db.collection("maintenance_requests")
                .whereEqualTo("tenantId", uid)
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .limit(3)
                .addSnapshotListener((value, error) -> {
                    if (error != null) {
                        Log.e(TAG, "Maintenance fetch failed", error);
                        return;
                    }
                    if (value != null && !value.isEmpty()) {
                        List<Map<String, Object>> requests = new ArrayList<>();
                        for (var doc : value.getDocuments()) {
                            requests.add(doc.getData());
                        }
                        maintenanceAdapter.updateList(requests);
                        tvMaintenanceHeader.setVisibility(View.VISIBLE);
                        rvRecentMaintenance.setVisibility(View.VISIBLE);
                    } else {
                        tvMaintenanceHeader.setVisibility(View.GONE);
                        rvRecentMaintenance.setVisibility(View.GONE);
                    }
                });
    }
}
