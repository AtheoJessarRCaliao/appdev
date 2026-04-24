package impastay.com.ui.listings;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.viewpager2.widget.ViewPager2;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.firestore.FirebaseFirestore;
import impastay.com.R;
import impastay.com.core.constants.FirestoreContract;
import impastay.com.core.models.RentalUnit;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.json.JSONObject;
import java.io.IOException;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ListingDetailsActivity extends AppCompatActivity implements OnMapReadyCallback {

    private ViewPager2 vpImageCarousel;
    private TextView tvImageIndicator;
    private TextView tvTitle, tvAddress, tvDescription;
    private LinearLayout layoutDetailCategories;
    private ChipGroup chipGroupAmenities;
    private FirebaseFirestore db;
    private String listingId;
    private RentalUnit currentUnit;
    private GoogleMap mMap;
    private final OkHttpClient client = new OkHttpClient();
    private NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(new Locale("en", "PH"));

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_listing_details);

        db = FirebaseFirestore.getInstance();
        listingId = getIntent().getStringExtra("listing_id");

        vpImageCarousel = findViewById(R.id.vpImageCarousel);
        tvImageIndicator = findViewById(R.id.tvImageIndicator);
        tvTitle = findViewById(R.id.tvDetailTitle);
        tvAddress = findViewById(R.id.tvDetailAddress);
        tvDescription = findViewById(R.id.tvDetailDescription);
        layoutDetailCategories = findViewById(R.id.layoutDetailCategories);
        chipGroupAmenities = findViewById(R.id.chipGroupAmenities);
        
        MaterialCardView btnBackCard = findViewById(R.id.btnBackCard);

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager().findFragmentById(R.id.mapDetail);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        if (btnBackCard != null) {
            btnBackCard.setOnClickListener(v -> finish());
        }
        
        findViewById(R.id.btnEditListing).setOnClickListener(v -> {
            if (listingId != null) {
                Intent intent = new Intent(this, AddListingActivity.class);
                intent.putExtra("listing_id", listingId);
                startActivity(intent);
            }
        });

        if (listingId != null) {
            loadListingDetails();
        } else {
            Toast.makeText(this, "Error: Listing not found", Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mMap = googleMap;
        updateMapLocation();
    }

    private void updateMapLocation() {
        if (mMap == null || currentUnit == null || (currentUnit.latitude == 0 && currentUnit.longitude == 0)) {
            return;
        }

        LatLng location = new LatLng(currentUnit.latitude, currentUnit.longitude);
        mMap.addMarker(new MarkerOptions().position(location).title(currentUnit.title));
        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(location, 15f));
        mMap.getUiSettings().setZoomControlsEnabled(true);
    }

    private void loadListingDetails() {
        db.collection(FirestoreContract.COLLECTION_UNITS).document(listingId).get()
            .addOnSuccessListener(documentSnapshot -> {
                currentUnit = documentSnapshot.toObject(RentalUnit.class);
                if (currentUnit != null) {
                    displayDetails(currentUnit);
                    updateMapLocation();
                }
            })
            .addOnFailureListener(e -> Toast.makeText(this, "Failed to load details", Toast.LENGTH_SHORT).show());
    }

    private void displayDetails(RentalUnit unit) {
        tvTitle.setText(unit.title);
        tvAddress.setText(unit.address);
        tvDescription.setText(unit.description);

        setupImageCarousel(unit.images);
        displayCategoryPricing(unit);

        if (unit.amenities != null) {
            chipGroupAmenities.removeAllViews();
            for (Map.Entry<String, Boolean> entry : unit.amenities.entrySet()) {
                if (Boolean.TRUE.equals(entry.getValue())) {
                    Chip chip = new Chip(this);
                    chip.setText(entry.getKey());
                    chip.setClickable(false);
                    chip.setCheckable(false);
                    chipGroupAmenities.addView(chip);
                }
            }
        }
    }

    private void displayCategoryPricing(RentalUnit unit) {
        layoutDetailCategories.removeAllViews();
        
        if (unit.categoryPrices != null && !unit.categoryPrices.isEmpty()) {
            for (Map.Entry<String, Double> entry : unit.categoryPrices.entrySet()) {
                String catName = entry.getKey();
                Double price = entry.getValue();
                Integer rooms = (unit.categoryRooms != null) ? unit.categoryRooms.get(catName) : 0;
                Integer capacity = (unit.categoryCapacities != null) ? unit.categoryCapacities.get(catName) : 0;

                View card = LayoutInflater.from(this).inflate(R.layout.item_room_option_card, layoutDetailCategories, false);
                
                TextView tvCat = card.findViewById(R.id.tvOptionCategory);
                TextView tvPrice = card.findViewById(R.id.tvOptionPrice);
                TextView tvCap = card.findViewById(R.id.tvOptionCapacity);
                TextView tvRooms = card.findViewById(R.id.tvOptionRooms);
                TextView tvRoomsLabel = card.findViewById(R.id.tvOptionRoomsLabel);
                
                tvCat.setText(catName);
                tvPrice.setText(currencyFormat.format(price));
                tvCap.setText(String.valueOf(capacity));
                tvRooms.setText(String.valueOf(rooms));

                // Dynamic Room Label Logic
                String lowerCat = catName.toLowerCase();
                if (lowerCat.contains("apartment") || lowerCat.contains("hotel") || lowerCat.contains("condo") || lowerCat.contains("resort") || lowerCat.contains("villa")) {
                    tvRoomsLabel.setText("ROOMS");
                } else {
                    tvRoomsLabel.setText("TOTAL " + catName.toUpperCase());
                }

                layoutDetailCategories.addView(card);
            }
        }
    }

    private void setupImageCarousel(List<String> images) {
        if (images == null || images.isEmpty()) {
            images = new ArrayList<>();
            images.add(""); 
        }

        ImageCarouselAdapter adapter = new ImageCarouselAdapter(this, images);
        vpImageCarousel.setAdapter(adapter);

        List<String> finalImages = images;
        vpImageCarousel.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                super.onPageSelected(position);
                tvImageIndicator.setText((position + 1) + "/" + finalImages.size());
            }
        });

        tvImageIndicator.setText("1/" + images.size());
    }
}
