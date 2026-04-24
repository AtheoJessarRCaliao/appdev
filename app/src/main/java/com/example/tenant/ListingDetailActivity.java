package com.example.tenant;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import com.bumptech.glide.Glide;
import com.example.tenant.adapters.AmenityAdapter;
import com.example.tenant.adapters.ImageGalleryAdapter;
import com.example.tenant.models.RentalUnit;
import com.example.tenant.models.User;
import com.example.tenant.utils.FirebaseConstants;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public class ListingDetailActivity extends AppCompatActivity implements OnMapReadyCallback {

    private static final String TAG = "ListingDetailActivity";
    private ViewPager2 vpGallery;
    private TabLayout tabDots;
    private ImageView ivOwnerAvatar;
    private TextView tvTitle, tvLocation, tvDescription, tvRating, tvOwnerName, tvBottomPrice;
    private Button btnBookNow, btnMessageOwner;
    private RecyclerView rvAmenities;
    private LinearLayout layoutRoomOptions;
    
    private String unitId;
    private RentalUnit currentUnit;
    private GoogleMap mMap;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_listing_detail);

        db = FirebaseFirestore.getInstance();

        // Initialize Views
        vpGallery = findViewById(R.id.vpImageGallery);
        tabDots = findViewById(R.id.tabDots);
        tvTitle = findViewById(R.id.tvDetailTitle);
        tvBottomPrice = findViewById(R.id.tvBottomPrice);
        tvLocation = findViewById(R.id.tvDetailLocation);
        tvDescription = findViewById(R.id.tvDetailDescription);
        tvRating = findViewById(R.id.tvDetailRating);
        tvOwnerName = findViewById(R.id.tvOwnerName);
        ivOwnerAvatar = findViewById(R.id.ivOwnerAvatar);
        rvAmenities = findViewById(R.id.rvAmenities);
        btnBookNow = findViewById(R.id.btnBookNow);
        btnMessageOwner = findViewById(R.id.btnMessageOwner);
        layoutRoomOptions = findViewById(R.id.layoutRoomOptions);

        Toolbar toolbar = findViewById(R.id.toolbarDetail);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("");
        }

        setupCarousel();

        // Initialize Map
        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.mapDetail);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        unitId = getIntent().getStringExtra("UNIT_ID");

        if (unitId != null) {
            fetchUnitDetails();
        } else {
            Toast.makeText(this, "Unit not found", Toast.LENGTH_SHORT).show();
            finish();
        }

        setupActions();
    }

    private void setupCarousel() {
        vpGallery.setOffscreenPageLimit(3);
        vpGallery.getChildAt(0).setOverScrollMode(View.OVER_SCROLL_NEVER);
    }

    private void setupActions() {
        btnBookNow.setOnClickListener(v -> {
            if (currentUnit != null) {
                Intent intent = new Intent(this, BookingFormActivity.class);
                intent.putExtra("UNIT_ID", currentUnit.getUnitId());
                double price = (currentUnit.getCategoryPrices() != null && !currentUnit.getCategoryPrices().isEmpty()) 
                        ? currentUnit.getCategoryPrices().get(0) 
                        : currentUnit.getBasePrice();
                intent.putExtra("UNIT_PRICE", price);
                intent.putExtra("OWNER_ID", currentUnit.getOwnerId());
                startActivity(intent);
            }
        });

        btnMessageOwner.setOnClickListener(v -> {
            if (currentUnit != null) {
                Intent intent = new Intent(this, ChatActivity.class);
                intent.putExtra("OWNER_ID", currentUnit.getOwnerId());
                startActivity(intent);
            }
        });
    }

    private void fetchUnitDetails() {
        db.collection(FirebaseConstants.COL_UNITS).document(unitId).get()
                .addOnSuccessListener(documentSnapshot -> {
                    currentUnit = documentSnapshot.toObject(RentalUnit.class);
                    if (currentUnit != null) {
                        currentUnit.setUnitId(documentSnapshot.getId());
                        currentUnit.discoverImages(documentSnapshot.getData());
                        displayDetails();
                        fetchOwnerDetails(currentUnit.getOwnerId());
                        updateMapLocation();
                    }
                })
                .addOnFailureListener(e -> Log.e(TAG, "Error fetching unit", e));
    }

    private void fetchOwnerDetails(String ownerId) {
        if (ownerId == null) return;
        db.collection(FirebaseConstants.COL_USERS).document(ownerId).get()
                .addOnSuccessListener(doc -> {
                    User owner = doc.toObject(User.class);
                    if (owner != null) {
                        tvOwnerName.setText("Hosted by " + (owner.getFullName() != null ? owner.getFullName() : "Property Owner"));
                        String profileUrl = owner.getSafeProfileImageUrl();
                        
                        Glide.with(this)
                                .load(profileUrl)
                                .placeholder(R.drawable.impa)
                                .error(R.drawable.impa)
                                .circleCrop()
                                .into(ivOwnerAvatar);
                    }
                });
    }

    private void displayDetails() {
        tvTitle.setText(currentUnit.getTitle());
        tvLocation.setText(currentUnit.getAddress());
        tvDescription.setText(currentUnit.getDescription() != null ? currentUnit.getDescription() : "No description available.");
        tvRating.setText(String.format(Locale.getDefault(), "%.1f", currentUnit.getRating()));

        double initialPrice = (currentUnit.getCategoryPrices() != null && !currentUnit.getCategoryPrices().isEmpty()) 
                ? currentUnit.getCategoryPrices().get(0) 
                : currentUnit.getBasePrice();
        tvBottomPrice.setText(String.format(Locale.getDefault(), "₱%,.2f", initialPrice));

        populateRoomOptions();

        // Setup Gallery
        List<String> rawImages = currentUnit.getImageUrls();
        List<String> validCloudinaryUrls = new ArrayList<>();
        if (rawImages != null) {
            for (String raw : rawImages) {
                String sanitized = RentalUnit.sanitizeUrl(raw);
                if (sanitized != null && sanitized.contains("cloudinary.com")) {
                    validCloudinaryUrls.add(sanitized);
                }
            }
        }

        if (!validCloudinaryUrls.isEmpty()) {
            vpGallery.setVisibility(View.VISIBLE);
            ImageGalleryAdapter adapter = new ImageGalleryAdapter(validCloudinaryUrls);
            vpGallery.setAdapter(adapter);
            if (validCloudinaryUrls.size() > 1) {
                vpGallery.setUserInputEnabled(true);
                tabDots.setVisibility(View.VISIBLE);
                new TabLayoutMediator(tabDots, vpGallery, (tab, position) -> {}).attach();
            } else {
                vpGallery.setUserInputEnabled(false);
                tabDots.setVisibility(View.GONE);
            }
        } else {
            vpGallery.setVisibility(View.GONE);
            tabDots.setVisibility(View.GONE);
        }

        // Setup Amenities
        List<String> amenities = currentUnit.getAmenities();
        if (amenities == null || amenities.isEmpty()) {
            amenities = Arrays.asList("Essentials included", "Cleaning before check-in", "Basic Toiletries", "Secure Entry");
        }
        AmenityAdapter amenityAdapter = new AmenityAdapter(amenities);
        rvAmenities.setLayoutManager(new LinearLayoutManager(this));
        rvAmenities.setAdapter(amenityAdapter);
    }

    private void populateRoomOptions() {
        if (layoutRoomOptions == null) return;
        layoutRoomOptions.removeAllViews();

        List<String> categories = currentUnit.getCategories();
        List<Double> prices = currentUnit.getCategoryPrices();
        List<Long> capacities = currentUnit.getCategoryCapacities();

        if (categories != null && !categories.isEmpty()) {
            for (int i = 0; i < categories.size(); i++) {
                View optionView = LayoutInflater.from(this).inflate(R.layout.item_room_option, layoutRoomOptions, false);
                
                TextView tvCat = optionView.findViewById(R.id.tvOptionCategory);
                TextView tvPrice = optionView.findViewById(R.id.tvOptionPrice);
                TextView tvCap = optionView.findViewById(R.id.tvOptionCapacity);

                tvCat.setText(categories.get(i));

                if (prices != null && i < prices.size()) {
                    tvPrice.setText(String.format(Locale.getDefault(), "₱%,.2f", prices.get(i)));
                } else {
                    tvPrice.setVisibility(View.GONE);
                }

                if (capacities != null && i < capacities.size()) {
                    tvCap.setText("Capacity: " + capacities.get(i));
                } else {
                    tvCap.setVisibility(View.GONE);
                }

                layoutRoomOptions.addView(optionView);
            }
        } else {
            View optionView = LayoutInflater.from(this).inflate(R.layout.item_room_option, layoutRoomOptions, false);
            TextView tvCat = optionView.findViewById(R.id.tvOptionCategory);
            TextView tvPrice = optionView.findViewById(R.id.tvOptionPrice);
            TextView tvCap = optionView.findViewById(R.id.tvOptionCapacity);

            tvCat.setText(currentUnit.getCategory() != null ? currentUnit.getCategory() : "Standard");
            tvPrice.setText(String.format(Locale.getDefault(), "₱%,.2f", currentUnit.getBasePrice()));
            tvCap.setText("Capacity: " + currentUnit.getCapacity());
            
            layoutRoomOptions.addView(optionView);
        }
    }

    @Override
    public void onMapReady(GoogleMap googleMap) {
        mMap = googleMap;
        updateMapLocation();
    }

    private void updateMapLocation() {
        if (mMap != null && currentUnit != null) {
            LatLng loc = new LatLng(currentUnit.getLatitude(), currentUnit.getLongitude());
            if (currentUnit.getLatitude() == 0) loc = new LatLng(14.5995, 120.9842);
            mMap.clear();
            mMap.addMarker(new MarkerOptions().position(loc).title(currentUnit.getTitle()));
            mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(loc, 15f));
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        supportFinishAfterTransition();
        return true;
    }
}
