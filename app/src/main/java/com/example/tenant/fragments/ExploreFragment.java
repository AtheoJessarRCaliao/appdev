package com.example.tenant.fragments;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.tenant.R;
import com.example.tenant.adapters.UnitAdapter;
import com.example.tenant.models.RentalUnit;
import com.example.tenant.utils.FirebaseConstants;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.material.chip.ChipGroup;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.List;

public class ExploreFragment extends Fragment implements OnMapReadyCallback {

    private static final String TAG = "ExploreFragment";
    private RecyclerView rvExploreUnits, rvFeatured;
    private UnitAdapter exploreAdapter, featuredAdapter;
    private FirebaseFirestore db;
    private EditText etExploreSearch;
    private TextView tvEmptyExplore;
    private ChipGroup cgCategories;
    private View layoutListView, cardMessage, cardNotificationTop, viewNotificationBadgeTop;
    private FrameLayout layoutMapView;
    
    private List<RentalUnit> allUnits = new ArrayList<>();
    private List<RentalUnit> featuredUnits = new ArrayList<>();
    private String currentSearchQuery = "";
    private String currentCategory = "All";
    private boolean isMapView = false;
    private GoogleMap mMap;
    private ListenerRegistration notificationsListener;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_explore, container, false);

        db = FirebaseFirestore.getInstance();
        
        // Bind views
        rvExploreUnits = view.findViewById(R.id.rvExploreUnits);
        rvFeatured = view.findViewById(R.id.rvFeatured);
        etExploreSearch = view.findViewById(R.id.etExploreSearch);
        tvEmptyExplore = view.findViewById(R.id.tvEmptyExplore);
        cgCategories = view.findViewById(R.id.cgCategories);
        layoutListView = view.findViewById(R.id.layoutListView);
        layoutMapView = view.findViewById(R.id.layoutMapView);
        
        // Navigation Icons
        cardMessage = view.findViewById(R.id.cardMessage);
        cardNotificationTop = view.findViewById(R.id.cardNotificationTop);
        viewNotificationBadgeTop = view.findViewById(R.id.viewNotificationBadgeTop);

        setupRecyclerViews();
        setupSearch();
        setupCategories();
        setupNavigationClick();
        
        // Initialize Map
        SupportMapFragment mapFragment = (SupportMapFragment) getChildFragmentManager()
                .findFragmentById(R.id.exploreMap);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        startRealtimeUpdates();
        fetchFeaturedUnits();
        listenForNotifications();

        return view;
    }

    private void setupRecyclerViews() {
        exploreAdapter = new UnitAdapter(new ArrayList<>());
        GridLayoutManager gridLayoutManager = new GridLayoutManager(getContext(), 2);
        rvExploreUnits.setLayoutManager(gridLayoutManager);
        rvExploreUnits.setAdapter(exploreAdapter);

        featuredAdapter = new UnitAdapter(new ArrayList<>()); 
        rvFeatured.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
        rvFeatured.setAdapter(featuredAdapter);
    }

    private void setupNavigationClick() {
        // Message click - goes to recent conversations
        if (cardMessage != null) {
            cardMessage.setOnClickListener(v -> {
                getParentFragmentManager().beginTransaction()
                        .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
                        .replace(R.id.nav_host_fragment, new MessagesFragment())
                        .addToBackStack(null)
                        .commit();
            });
        }

        // Notification click
        if (cardNotificationTop != null) {
            cardNotificationTop.setOnClickListener(v -> {
                getParentFragmentManager().beginTransaction()
                        .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
                        .replace(R.id.nav_host_fragment, new NotificationsFragment())
                        .addToBackStack(null)
                        .commit();
                
                if (viewNotificationBadgeTop != null) {
                    viewNotificationBadgeTop.setVisibility(View.GONE);
                }
            });
        }
    }

    private void listenForNotifications() {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) return;

        notificationsListener = db.collection("notifications")
                .whereEqualTo("receiverId", uid)
                .whereEqualTo("read", false)
                .addSnapshotListener((value, error) -> {
                    if (error != null) return;
                    if (value != null && !value.isEmpty()) {
                        if (viewNotificationBadgeTop != null) {
                            viewNotificationBadgeTop.setVisibility(View.VISIBLE);
                        }
                    } else {
                        if (viewNotificationBadgeTop != null) {
                            viewNotificationBadgeTop.setVisibility(View.GONE);
                        }
                    }
                });
    }

    private void setupSearch() {
        etExploreSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentSearchQuery = s != null ? s.toString().toLowerCase() : "";
                applyFilters();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    private void setupCategories() {
        cgCategories.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                currentCategory = "All";
            } else {
                int id = checkedIds.get(0);
                if (id == R.id.chipAll) currentCategory = "All";
                else if (id == R.id.chipResort) currentCategory = "Resort";
                else if (id == R.id.chipHotel) currentCategory = "Hotel";
                else if (id == R.id.chipAdventure) currentCategory = "Adventure";
                else if (id == R.id.chipRestaurant) currentCategory = "Restaurant";
            }
            applyFilters();
        });
    }

    private void startRealtimeUpdates() {
        db.collection(FirebaseConstants.COL_UNITS)
                .addSnapshotListener((value, error) -> {
                    if (error != null) return;
                    if (value != null) {
                        allUnits.clear();
                        for (DocumentSnapshot doc : value.getDocuments()) {
                            RentalUnit unit = doc.toObject(RentalUnit.class);
                            if (unit != null) {
                                unit.setUnitId(doc.getId());
                                unit.discoverImages(doc.getData());
                                allUnits.add(unit);
                            }
                        }
                        applyFilters();
                    }
                });
    }

    private void fetchFeaturedUnits() {
        db.collection(FirebaseConstants.COL_UNITS)
                .whereEqualTo("featured", true)
                .limit(5)
                .addSnapshotListener((value, error) -> {
                    if (error != null) return;
                    if (value != null) {
                        List<RentalUnit> list = new ArrayList<>();
                        for (DocumentSnapshot doc : value.getDocuments()) {
                            RentalUnit unit = doc.toObject(RentalUnit.class);
                            if (unit != null) {
                                unit.setUnitId(doc.getId());
                                unit.discoverImages(doc.getData());
                                list.add(unit);
                            }
                        }
                        featuredUnits = list;
                        featuredAdapter.updateList(featuredUnits);
                        View label = getView() != null ? getView().findViewById(R.id.tvFeaturedLabel) : null;
                        if (label != null) label.setVisibility(featuredUnits.isEmpty() ? View.GONE : View.VISIBLE);
                        rvFeatured.setVisibility(featuredUnits.isEmpty() ? View.GONE : View.VISIBLE);
                    }
                });
    }

    private void applyFilters() {
        List<RentalUnit> filteredList = new ArrayList<>();
        for (RentalUnit unit : allUnits) {
            String title = unit.getTitle();
            String address = unit.getAddress();
            String category = unit.getCategory();

            boolean matchesSearch = (title != null && title.toLowerCase().contains(currentSearchQuery)) ||
                    (address != null && address.toLowerCase().contains(currentSearchQuery));
            
            boolean matchesCategory = currentCategory.equals("All") || 
                    (category != null && category.equalsIgnoreCase(currentCategory));

            if (matchesSearch && matchesCategory) {
                filteredList.add(unit);
            }
        }
        exploreAdapter.updateList(filteredList);
        tvEmptyExplore.setVisibility(filteredList.isEmpty() ? View.VISIBLE : View.GONE);
        if (isMapView) updateMapMarkers();
    }

    @Override public void onMapReady(@NonNull GoogleMap googleMap) {
        mMap = googleMap;
        updateMapLocation();
    }

    private void updateMapLocation() {
        LatLng center = new LatLng(8.2917, 125.0000);
        if (mMap != null) mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(center, 10f));
    }

    private void updateMapMarkers() {
        if (mMap == null) return;
        mMap.clear();
        for (RentalUnit unit : allUnits) {
            if (unit.getLatitude() != 0) {
                LatLng loc = new LatLng(unit.getLatitude(), unit.getLongitude());
                mMap.addMarker(new MarkerOptions().position(loc).title(unit.getTitle()));
            }
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (notificationsListener != null) notificationsListener.remove();
    }
}
