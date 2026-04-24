package impastay.com.ui.listings;

import android.content.ClipData;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import com.airbnb.lottie.LottieAnimationView;
import com.bumptech.glide.Glide;
import com.cloudinary.android.MediaManager;
import com.cloudinary.android.callback.ErrorInfo;
import com.cloudinary.android.callback.UploadCallback;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import impastay.com.R;
import impastay.com.core.constants.FirestoreContract;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

public class AddListingActivity extends AppCompatActivity {
    private static final String TAG = "AddListingActivity";
    private static final int PICK_IMAGE_REQUEST = 1;

    private TextInputEditText etTitle, etDescription, etAddress;
    private ChipGroup chipGroupCategories, chipGroupAmenities;
    private LinearLayout layoutCategoryPrices;
    private Button btnSave;
    private LottieAnimationView lottieLoading, lottieCelebration;
    private MaterialCardView cardImageSelect, btnBackCard;
    private ImageView ivSelectedImage;
    private TextView tvUploadLabel;
    private View layoutLottieOverlay;
    private List<Uri> imageUris = new ArrayList<>();
    private MaterialToolbar toolbar;

    private FirebaseFirestore db;
    private String ownerId;
    private String listingId = null;
    private double latitude = 0, longitude = 0;

    private final String[] CATEGORIES = {"Apartment", "House", "Condo", "Villa", "Cabin", "Studio", "Hotel Room", "Resort", "Pad", "Mini House"};
    private Map<String, View> categoryFormMap = new HashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_listing);

        db = FirebaseFirestore.getInstance();
        ownerId = FirebaseAuth.getInstance().getUid();

        if (ownerId == null) {
            Toast.makeText(this, "Authentication error.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        // Initialize Views
        toolbar = findViewById(R.id.toolbar);
        etTitle = findViewById(R.id.etTitle);
        etDescription = findViewById(R.id.etDescription);
        etAddress = findViewById(R.id.etAddress);
        chipGroupCategories = findViewById(R.id.chipGroupCategories);
        layoutCategoryPrices = findViewById(R.id.layoutCategoryPrices);
        chipGroupAmenities = findViewById(R.id.chipGroupAmenities);
        btnSave = findViewById(R.id.btnSave);
        layoutLottieOverlay = findViewById(R.id.layoutLottieOverlay);
        lottieLoading = findViewById(R.id.lottieLoading);
        lottieCelebration = findViewById(R.id.lottieCelebration);
        cardImageSelect = findViewById(R.id.cardImageSelect);
        ivSelectedImage = findViewById(R.id.ivSelectedImage);
        tvUploadLabel = findViewById(R.id.tvUploadLabel);
        btnBackCard = findViewById(R.id.btnBackCard);

        setupCategories();
        
        if (getIntent().hasExtra("listing_id")) {
            listingId = getIntent().getStringExtra("listing_id");
            loadListingData(listingId);
        }

        cardImageSelect.setOnClickListener(v -> openFileChooser());
        btnSave.setOnClickListener(v -> validateAndProcess());
        
        if (btnBackCard != null) {
            btnBackCard.setOnClickListener(v -> finish());
        }
    }

    private void setupCategories() {
        chipGroupCategories.removeAllViews();
        for (String cat : CATEGORIES) {
            Chip chip = new Chip(this, null, R.style.CustomChipStyle);
            chip.setText(cat);
            chip.setCheckable(true);
            chip.setClickable(true);
            chip.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (isChecked) {
                    addCategoryFormRow(cat);
                } else {
                    removeCategoryFormRow(cat);
                }
            });
            chipGroupCategories.addView(chip);
        }
    }

    private void addCategoryFormRow(String category) {
        if (categoryFormMap.containsKey(category)) return;

        View rowView = LayoutInflater.from(this).inflate(R.layout.item_category_price_row, layoutCategoryPrices, false);
        TextView tvCatName = rowView.findViewById(R.id.tvRowCategoryName);
        TextView tvRoomsLabel = rowView.findViewById(R.id.tvRowRoomsLabel);
        
        tvCatName.setText(category);
        
        // Update label based on category type
        String lowerCat = category.toLowerCase();
        if (lowerCat.contains("apartment") || lowerCat.contains("hotel") || lowerCat.contains("condo") || lowerCat.contains("resort") || lowerCat.contains("villa")) {
            tvRoomsLabel.setText("Rooms");
        } else {
            tvRoomsLabel.setText("Number of " + category);
        }
        
        layoutCategoryPrices.addView(rowView);
        categoryFormMap.put(category, rowView);
    }

    private void removeCategoryFormRow(String category) {
        View row = categoryFormMap.remove(category);
        if (row != null) {
            layoutCategoryPrices.removeView(row);
        }
    }

    private void openFileChooser() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        startActivityForResult(Intent.createChooser(intent, "Select Picture"), PICK_IMAGE_REQUEST);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        
        if (requestCode == PICK_IMAGE_REQUEST && resultCode == RESULT_OK && data != null) {
            imageUris.clear();
            if (data.getClipData() != null) {
                ClipData clipData = data.getClipData();
                for (int i = 0; i < clipData.getItemCount(); i++) {
                    imageUris.add(clipData.getItemAt(i).getUri());
                }
            } else if (data.getData() != null) {
                imageUris.add(data.getData());
            }
            
            if (!imageUris.isEmpty()) {
                Glide.with(this).load(imageUris.get(0)).into(ivSelectedImage);
                if (tvUploadLabel != null) {
                    tvUploadLabel.setText(imageUris.size() + " images selected");
                }
            }
        }
    }

    private void validateAndProcess() {
        if (TextUtils.isEmpty(etTitle.getText())) {
            etTitle.setError("Title is required");
            return;
        }
        if (categoryFormMap.isEmpty()) {
            Toast.makeText(this, "Please select at least one category", Toast.LENGTH_SHORT).show();
            return;
        }
        
        for (Map.Entry<String, View> entry : categoryFormMap.entrySet()) {
            View row = entry.getValue();
            TextInputLayout tilPrice = row.findViewById(R.id.tilRowPrice);
            TextInputLayout tilCap = row.findViewById(R.id.tilRowCapacity);
            TextInputLayout tilRooms = row.findViewById(R.id.tilRowRooms);
            
            if (TextUtils.isEmpty(tilPrice.getEditText().getText())) {
                tilPrice.getEditText().setError("Required");
                return;
            }
            if (TextUtils.isEmpty(tilCap.getEditText().getText())) {
                tilCap.getEditText().setError("Required");
                return;
            }
            if (TextUtils.isEmpty(tilRooms.getEditText().getText())) {
                tilRooms.getEditText().setError("Required");
                return;
            }
        }

        if (TextUtils.isEmpty(etAddress.getText())) {
            etAddress.setError("Location is required");
            return;
        }

        showLoading(true);

        if (!imageUris.isEmpty()) {
            uploadImagesToCloudinary();
        } else {
            saveListingToFirestore(new ArrayList<>());
        }
    }

    private void showLoading(boolean loading) {
        if (layoutLottieOverlay == null) return;
        if (loading) {
            layoutLottieOverlay.setVisibility(View.VISIBLE);
            lottieLoading.setVisibility(View.VISIBLE);
            lottieLoading.playAnimation();
            btnSave.setEnabled(false);
        } else {
            layoutLottieOverlay.setVisibility(View.GONE);
            lottieLoading.setVisibility(View.GONE);
            lottieLoading.cancelAnimation();
            btnSave.setEnabled(true);
        }
    }

    private void uploadImagesToCloudinary() {
        List<String> uploadedUrls = new ArrayList<>();
        AtomicInteger uploadCount = new AtomicInteger(0);
        int totalImages = imageUris.size();

        for (Uri uri : imageUris) {
            MediaManager.get().upload(uri)
                .unsigned("impastay_preset")
                .option("unsigned", true)
                .option("cloud_name", "dvhbvzjbe")
                .option("folder", "units/" + ownerId)
                .callback(new UploadCallback() {
                    @Override public void onStart(String requestId) {}
                    @Override public void onProgress(String requestId, long bytes, long totalBytes) {}
                    @Override
                    public void onSuccess(String requestId, Map resultData) {
                        String publicUrl = (String) resultData.get("secure_url");
                        uploadedUrls.add(publicUrl);
                        if (uploadCount.incrementAndGet() == totalImages) {
                            runOnUiThread(() -> saveListingToFirestore(uploadedUrls));
                        }
                    }
                    @Override
                    public void onError(String requestId, ErrorInfo error) {
                        Log.e(TAG, "Cloudinary Error: " + error.getDescription());
                        if (uploadCount.incrementAndGet() == totalImages) {
                            runOnUiThread(() -> saveListingToFirestore(uploadedUrls));
                        }
                    }
                    @Override public void onReschedule(String requestId, ErrorInfo error) {}
                }).dispatch();
        }
    }

    private void saveListingToFirestore(List<String> imageUrls) {
        Map<String, Object> unit = new HashMap<>();
        unit.put(FirestoreContract.FIELD_OWNER_ID, ownerId);
        unit.put("createdBy", ownerId);
        unit.put("title", etTitle.getText().toString().trim());
        unit.put("description", etDescription.getText().toString().trim());
        unit.put("address", etAddress.getText().toString().trim());
        unit.put("latitude", latitude);
        unit.put("longitude", longitude);
        unit.put(FirestoreContract.FIELD_STATUS, FirestoreContract.STATUS_UNIT_AVAILABLE);
        unit.put(FirestoreContract.FIELD_UPDATED_AT, FieldValue.serverTimestamp());

        // Multi-category pricing, capacity and rooms
        Map<String, Double> categoryPrices = new HashMap<>();
        Map<String, Integer> categoryCapacities = new HashMap<>();
        Map<String, Integer> categoryRooms = new HashMap<>();
        List<String> selectedCategories = new ArrayList<>();
        
        double minPrice = Double.MAX_VALUE;
        int totalRooms = 0;
        int maxCap = 0;
        
        for (Map.Entry<String, View> entry : categoryFormMap.entrySet()) {
            View row = entry.getValue();
            TextInputLayout tilPrice = row.findViewById(R.id.tilRowPrice);
            TextInputLayout tilCap = row.findViewById(R.id.tilRowCapacity);
            TextInputLayout tilRooms = row.findViewById(R.id.tilRowRooms);
            
            String priceStr = tilPrice.getEditText().getText().toString();
            String capStr = tilCap.getEditText().getText().toString();
            String roomStr = tilRooms.getEditText().getText().toString();
            
            double price = Double.parseDouble(priceStr);
            int capacity = Integer.parseInt(capStr);
            int rooms = Integer.parseInt(roomStr);
            
            categoryPrices.put(entry.getKey(), price);
            categoryCapacities.put(entry.getKey(), capacity);
            categoryRooms.put(entry.getKey(), rooms);
            selectedCategories.add(entry.getKey());
            
            if (price < minPrice) minPrice = price;
            if (capacity > maxCap) maxCap = capacity;
            totalRooms += rooms;
        }
        
        unit.put("categoryPrices", categoryPrices);
        unit.put("categoryCapacities", categoryCapacities);
        unit.put("categoryRooms", categoryRooms);
        unit.put("categories", selectedCategories);
        unit.put("basePrice", minPrice); 
        unit.put("rooms", totalRooms);
        unit.put("capacity", maxCap);
        unit.put("category", selectedCategories.get(0));

        Map<String, Boolean> amenities = new HashMap<>();
        for (int i = 0; i < chipGroupAmenities.getChildCount(); i++) {
            Chip chip = (Chip) chipGroupAmenities.getChildAt(i);
            amenities.put(chip.getText().toString(), chip.isChecked());
        }
        unit.put("amenities", amenities);

        if (imageUrls != null && !imageUrls.isEmpty()) {
            unit.put("images", imageUrls);
        }

        if (listingId == null) {
            unit.put(FirestoreContract.FIELD_CREATED_AT, FieldValue.serverTimestamp());
            db.collection(FirestoreContract.COLLECTION_UNITS).add(unit)
                .addOnSuccessListener(doc -> {
                    db.collection(FirestoreContract.COLLECTION_UNITS).document(doc.getId())
                      .update(FirestoreContract.FIELD_ID, doc.getId());
                    handleSuccess();
                })
                .addOnFailureListener(e -> handleFailure("Firestore Error: " + e.getMessage()));
        } else {
            db.collection(FirestoreContract.COLLECTION_UNITS).document(listingId).update(unit)
                .addOnSuccessListener(aVoid -> handleSuccess())
                .addOnFailureListener(e -> handleFailure("Update Error: " + e.getMessage()));
        }
    }

    private void handleFailure(String message) {
        Log.e(TAG, message);
        showLoading(false);
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    private void handleSuccess() {
        if (layoutLottieOverlay != null) {
            layoutLottieOverlay.setVisibility(View.VISIBLE);
            lottieLoading.setVisibility(View.GONE);
            lottieCelebration.setVisibility(View.VISIBLE);
            lottieCelebration.playAnimation();
        }
        Toast.makeText(this, "Success!", Toast.LENGTH_SHORT).show();
        new android.os.Handler().postDelayed(this::finish, 2000);
    }

    private void loadListingData(String id) {
        db.collection(FirestoreContract.COLLECTION_UNITS).document(id).get()
            .addOnSuccessListener(doc -> {
                if (doc.exists()) {
                    etTitle.setText(doc.getString("title"));
                    etDescription.setText(doc.getString("description"));
                    etAddress.setText(doc.getString("address"));
                    latitude = doc.getDouble("latitude") != null ? doc.getDouble("latitude") : 0;
                    longitude = doc.getDouble("longitude") != null ? doc.getDouble("longitude") : 0;

                    Map<String, Double> categoryPrices = (Map<String, Double>) doc.get("categoryPrices");
                    Map<String, Object> rawCapacities = (Map<String, Object>) doc.get("categoryCapacities");
                    Map<String, Object> rawRooms = (Map<String, Object>) doc.get("categoryRooms");
                    
                    if (categoryPrices != null) {
                        for (int i = 0; i < chipGroupCategories.getChildCount(); i++) {
                            Chip chip = (Chip) chipGroupCategories.getChildAt(i);
                            String catName = chip.getText().toString();
                            if (categoryPrices.containsKey(catName)) {
                                chip.setChecked(true);
                                View row = categoryFormMap.get(catName);
                                if (row != null) {
                                    TextInputLayout tilPrice = row.findViewById(R.id.tilRowPrice);
                                    TextInputLayout tilCap = row.findViewById(R.id.tilRowCapacity);
                                    TextInputLayout tilRooms = row.findViewById(R.id.tilRowRooms);
                                    
                                    tilPrice.getEditText().setText(String.valueOf(categoryPrices.get(catName)));
                                    if (rawCapacities != null && rawCapacities.containsKey(catName)) {
                                        tilCap.getEditText().setText(String.valueOf(rawCapacities.get(catName)));
                                    }
                                    if (rawRooms != null && rawRooms.containsKey(catName)) {
                                        tilRooms.getEditText().setText(String.valueOf(rawRooms.get(catName)));
                                    }
                                }
                            }
                        }
                    }

                    List<String> images = (List<String>) doc.get("images");
                    if (images != null && !images.isEmpty()) {
                        Glide.with(this).load(images.get(0)).into(ivSelectedImage);
                        if (tvUploadLabel != null) tvUploadLabel.setText(images.size() + " images");
                    }

                    Map<String, Boolean> amenities = (Map<String, Boolean>) doc.get("amenities");
                    if (amenities != null) {
                        for (int i = 0; i < chipGroupAmenities.getChildCount(); i++) {
                            Chip chip = (Chip) chipGroupAmenities.getChildAt(i);
                            if (amenities.containsKey(chip.getText().toString())) {
                                chip.setChecked(Boolean.TRUE.equals(amenities.get(chip.getText().toString())));
                            }
                        }
                    }
                }
            });
    }
}
