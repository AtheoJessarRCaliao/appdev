package com.example.tenant;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.util.Pair;

import com.airbnb.lottie.LottieAnimationView;
import com.bumptech.glide.Glide;
import com.cloudinary.android.MediaManager;
import com.cloudinary.android.callback.ErrorInfo;
import com.cloudinary.android.callback.UploadCallback;
import com.example.tenant.models.Booking;
import com.example.tenant.models.Invoice;
import com.example.tenant.models.Notification;
import com.example.tenant.models.RentalUnit;
import com.example.tenant.models.User;
import com.example.tenant.utils.CloudinaryManager;
import com.example.tenant.utils.FirebaseConstants;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.textfield.TextInputLayout;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

public class BookingFormActivity extends AppCompatActivity {

    private static final String TAG = "BookingForm";
    private static final int PICK_IMAGE_REQUEST = 101;
    
    private TextView tvSelectedDates, tvTotalAmount, tvPriceBreakdown;
    private TextView tvUnitTitle, tvUnitPrice, tvSelectCategoryLabel, tvQuantityLabel, tvTotalOccupantsDisplay;
    private ImageView ivUnitImage;
    private Button btnSelectDates, btnConfirmBooking;
    private TextInputEditText etMaleGuests, etFemaleGuests, etForeignerGuests, etForeignerCountry;
    private TextInputLayout tilPartialAmount, tilForeignerCountry;
    private RadioGroup rgPaymentMethod, rgPaymentType;
    private RadioButton rbCash;
    private LinearLayout layoutRoomCategories, layoutQuantitySection;
    private ChipGroup cgUnitQuantity;
    private View svCategoryChips;
    
    // GCash Proof of Payment views
    private LinearLayout layoutGCashDetails;
    private ImageView ivProofOfPayment;
    private MaterialCardView cardProofOfPayment;
    private Uri proofImageUri;
    
    private long startDateMillis = 0, endDateMillis = 0;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private double basePricePerNight;
    private String unitId, ownerId;
    private double calculatedTotal = 0.0;
    private String tenantName = "Guest";
    private String tenantEmail = "";
    private String unitTitleStr = "";
    private String unitAddressStr = "";
    
    private String selectedCategoryName = "";
    private double selectedCategoryPrice = 0.0;
    private int selectedCategoryCapacity = 0;
    private int selectedQuantity = 1;
    
    private List<Pair<Long, Long>> bookedRanges = new ArrayList<>();
    private List<MaterialCardView> categoryCards = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_booking_form);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        tvSelectedDates = findViewById(R.id.tvSelectedDates);
        tvTotalAmount = findViewById(R.id.tvTotalAmount);
        tvPriceBreakdown = findViewById(R.id.tvPriceBreakdown);
        
        tvUnitTitle = findViewById(R.id.tvBookingFormUnitTitle);
        tvUnitPrice = findViewById(R.id.tvBookingFormPrice);
        ivUnitImage = findViewById(R.id.ivBookingFormUnitImage);
        
        btnSelectDates = findViewById(R.id.btnSelectDates);
        btnConfirmBooking = findViewById(R.id.btnConfirmBooking);
        
        // Guest Details
        etMaleGuests = findViewById(R.id.etMaleGuests);
        etFemaleGuests = findViewById(R.id.etFemaleGuests);
        etForeignerGuests = findViewById(R.id.etForeignerGuests);
        etForeignerCountry = findViewById(R.id.etForeignerCountry);
        tilForeignerCountry = findViewById(R.id.tilForeignerCountry);
        tvTotalOccupantsDisplay = findViewById(R.id.tvTotalOccupantsDisplay);
        
        tilPartialAmount = findViewById(R.id.tilPartialAmount);
        
        rgPaymentMethod = findViewById(R.id.rgPaymentMethod);
        rgPaymentType = findViewById(R.id.rgPaymentType);
        rbCash = findViewById(R.id.rbCash);
        
        tvSelectCategoryLabel = findViewById(R.id.tvSelectCategoryLabel);
        layoutRoomCategories = findViewById(R.id.layoutRoomCategories);
        svCategoryChips = findViewById(R.id.svCategoryChips);
        
        layoutQuantitySection = findViewById(R.id.layoutQuantitySection);
        tvQuantityLabel = findViewById(R.id.tvQuantityLabel);
        cgUnitQuantity = findViewById(R.id.cgUnitQuantity);

        // GCash Details
        layoutGCashDetails = findViewById(R.id.layoutGCashDetails);
        ivProofOfPayment = findViewById(R.id.ivProofOfPayment);
        cardProofOfPayment = findViewById(R.id.cardProofOfPayment);

        unitId = getIntent().getStringExtra("UNIT_ID");
        basePricePerNight = getIntent().getDoubleExtra("UNIT_PRICE", 0.0);
        ownerId = getIntent().getStringExtra("OWNER_ID");

        if (unitId == null || ownerId == null) {
            Toast.makeText(this, "Error: Missing unit data", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        fetchUnitDetails();
        fetchTenantName();
        fetchBookedDates();
        setupGuestListeners();

        btnSelectDates.setOnClickListener(v -> showDatePicker());
        btnConfirmBooking.setOnClickListener(v -> submitBooking());
        
        cardProofOfPayment.setOnClickListener(v -> selectProofImage());

        rgPaymentMethod.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.rbGCash) {
                layoutGCashDetails.setVisibility(View.VISIBLE);
            } else {
                layoutGCashDetails.setVisibility(View.GONE);
            }
        });

        rgPaymentType.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.rbPartialPayment) {
                tilPartialAmount.setVisibility(View.VISIBLE);
                rbCash.setVisibility(View.GONE);
                if (rbCash.isChecked()) {
                    rgPaymentMethod.clearCheck();
                }
            } else {
                tilPartialAmount.setVisibility(View.GONE);
                rbCash.setVisibility(View.VISIBLE);
            }
            updateTotalDisplay();
        });

        TextInputEditText etPartialAmount = findViewById(R.id.etPartialAmount);
        if (etPartialAmount != null) {
            etPartialAmount.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                    updateTotalDisplay();
                }
                @Override public void afterTextChanged(Editable s) {}
            });
        }

        tvTotalAmount.setText("₱0.00");
    }

    private void selectProofImage() {
        Intent intent = new Intent(Intent.ACTION_PICK);
        intent.setType("image/*");
        startActivityForResult(intent, PICK_IMAGE_REQUEST);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_IMAGE_REQUEST && resultCode == RESULT_OK && data != null && data.getData() != null) {
            proofImageUri = data.getData();
            
            ivProofOfPayment.setImageTintList(null);
            ivProofOfPayment.setPadding(0, 0, 0, 0);
            
            Glide.with(this)
                    .load(proofImageUri)
                    .centerCrop()
                    .into(ivProofOfPayment);
            
            findViewById(R.id.tvUploadHint).setVisibility(View.GONE);
        }
    }

    private void setupGuestListeners() {
        TextWatcher guestWatcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                updateTotalOccupants();
            }
            @Override public void afterTextChanged(Editable s) {}
        };

        etMaleGuests.addTextChangedListener(guestWatcher);
        etFemaleGuests.addTextChangedListener(guestWatcher);
        etForeignerGuests.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                String val = s.toString().trim();
                int foreignerCount = 0;
                try {
                    foreignerCount = val.isEmpty() ? 0 : Integer.parseInt(val);
                } catch (Exception e) {}
                
                tilForeignerCountry.setVisibility(foreignerCount > 0 ? View.VISIBLE : View.GONE);
                updateTotalOccupants();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    private void updateTotalOccupants() {
        int male = getIntFromEditText(etMaleGuests);
        int female = getIntFromEditText(etFemaleGuests);
        int foreigner = getIntFromEditText(etForeignerGuests);
        
        // Count only Male and Female for the total occupants check as requested
        int totalToValidate = male + female;
        int maxTotalAllowed = selectedCategoryCapacity * selectedQuantity;
        
        tvTotalOccupantsDisplay.setText("Total Guests: " + (male + female + foreigner) + " (Max capacity: " + maxTotalAllowed + ")");
        
        if (totalToValidate > maxTotalAllowed) {
            tvTotalOccupantsDisplay.setTextColor(getResources().getColor(android.R.color.holo_red_dark));
        } else {
            tvTotalOccupantsDisplay.setTextColor(getResources().getColor(R.color.gray));
        }
    }

    private int getIntFromEditText(TextInputEditText et) {
        String s = et.getText().toString().trim();
        try {
            return s.isEmpty() ? 0 : Integer.parseInt(s);
        } catch (Exception e) {
            return 0;
        }
    }

    private void fetchTenantName() {
        String uid = mAuth.getUid();
        if (uid != null) {
            db.collection(FirebaseConstants.COL_USERS).document(uid).get()
                    .addOnSuccessListener(documentSnapshot -> {
                        User user = documentSnapshot.toObject(User.class);
                        if (user != null) {
                            if (user.getFullName() != null) tenantName = user.getFullName();
                            if (user.getEmail() != null) tenantEmail = user.getEmail();
                        }
                    });
        }
    }

    private void fetchUnitDetails() {
        db.collection(FirebaseConstants.COL_UNITS).document(unitId).get()
                .addOnSuccessListener(documentSnapshot -> {
                    RentalUnit unit = documentSnapshot.toObject(RentalUnit.class);
                    if (unit != null) {
                        unit.setUnitId(documentSnapshot.getId());
                        unit.discoverImages(documentSnapshot.getData());
                        
                        unitTitleStr = unit.getTitle();
                        unitAddressStr = unit.getAddress();
                        
                        tvUnitTitle.setText(unitTitleStr);
                        
                        TextView tvAddress = findViewById(R.id.tvBookingFormAddress);
                        if (tvAddress != null) tvAddress.setText(unitAddressStr);

                        setupCategorySelection(unit);

                        String imageUrl = unit.getSafeImageUrl();
                        if (imageUrl != null) {
                            Glide.with(this)
                                    .load(imageUrl)
                                    .placeholder(R.mipmap.ic_launcher)
                                    .centerCrop()
                                    .into(ivUnitImage);
                        } else {
                            ivUnitImage.setImageResource(R.mipmap.ic_launcher);
                        }
                    }
                });
    }

    private void setupCategorySelection(RentalUnit unit) {
        List<String> categories = unit.getCategories();
        List<Long> capacities = unit.getCategoryCapacities();
        List<Double> prices = unit.getCategoryPrices();
        List<Long> rooms = unit.getCategoryRooms();

        if (categories != null && !categories.isEmpty()) {
            findViewById(R.id.layoutCategoryHeader).setVisibility(View.VISIBLE);
            svCategoryChips.setVisibility(View.VISIBLE);
            layoutRoomCategories.removeAllViews();
            categoryCards.clear();

            for (int i = 0; i < categories.size(); i++) {
                String catName = categories.get(i);
                double catPrice = (prices != null && i < prices.size()) ? prices.get(i) : unit.getBasePrice();
                int catCap = (capacities != null && i < capacities.size()) ? capacities.get(i).intValue() : unit.getCapacity();
                int catRooms = (rooms != null && i < rooms.size()) ? rooms.get(i).intValue() : 1;

                View cardView = LayoutInflater.from(this).inflate(R.layout.item_category_selection, layoutRoomCategories, false);
                MaterialCardView card = cardView.findViewById(R.id.cardCategory);
                TextView tvName = cardView.findViewById(R.id.tvCategoryName);
                TextView tvPrice = cardView.findViewById(R.id.tvCategoryPrice);
                TextView tvCap = cardView.findViewById(R.id.tvCategoryCapacity);

                tvName.setText(catName);
                tvPrice.setText(String.format(Locale.getDefault(), "₱%,.0f", catPrice));
                tvCap.setText("Capacity: " + catCap);

                int index = i;
                card.setOnClickListener(v -> selectCategory(index, catName, catPrice, catCap, catRooms));

                layoutRoomCategories.addView(cardView);
                categoryCards.add(card);

                if (i == 0) selectCategory(0, catName, catPrice, catCap, catRooms);
            }
        } else {
            selectedCategoryName = unit.getCategory() != null ? unit.getCategory() : "Standard";
            selectedCategoryPrice = unit.getBasePrice();
            selectedCategoryCapacity = unit.getCapacity();
            
            tvUnitPrice.setText(String.format(Locale.getDefault(), "₱%,.2f/night", selectedCategoryPrice));
            updateTotalOccupants();
        }
    }

    private void selectCategory(int index, String name, double price, int capacity, int rooms) {
        selectedCategoryName = name;
        selectedCategoryPrice = price;
        selectedCategoryCapacity = capacity;

        // Update UI
        tvUnitPrice.setText(String.format(Locale.getDefault(), "₱%,.2f/night", selectedCategoryPrice));
        setupQuantitySelection(name, rooms);
        updateTotalOccupants();
        calculateTotal();

        // Update visual selection
        for (int i = 0; i < categoryCards.size(); i++) {
            MaterialCardView card = categoryCards.get(i);
            if (i == index) {
                card.setStrokeColor(getResources().getColor(R.color.primary));
                card.setStrokeWidth(6);
                card.setCardBackgroundColor(getResources().getColor(R.color.accent));
                
                ImageView check = card.findViewById(R.id.ivSelectedCheck);
                if (check != null) check.setVisibility(View.VISIBLE);
            } else {
                card.setStrokeColor(getResources().getColor(android.R.color.transparent));
                card.setStrokeWidth(0);
                card.setCardBackgroundColor(getResources().getColor(R.color.white));
                
                ImageView check = card.findViewById(R.id.ivSelectedCheck);
                if (check != null) check.setVisibility(View.INVISIBLE);
            }
        }
    }

    private void setupQuantitySelection(String category, int maxAvailable) {
        if (maxAvailable <= 1) {
            layoutQuantitySection.setVisibility(View.GONE);
            selectedQuantity = 1;
            updateTotalOccupants();
            return;
        }

        layoutQuantitySection.setVisibility(View.VISIBLE);
        String label = getQuantityLabel(category);
        tvQuantityLabel.setText("How many " + label + " to book?");
        
        cgUnitQuantity.removeAllViews();
        for (int i = 1; i <= Math.min(maxAvailable, 10); i++) {
            Chip chip = new Chip(this);
            chip.setText(String.valueOf(i));
            chip.setCheckable(true);
            chip.setClickable(true);
            
            chip.setChipMinHeight(120f); 
            chip.setMinWidth(120);
            chip.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
            chip.setTextSize(16f);
            
            int primary = getResources().getColor(R.color.primary);
            int white = getResources().getColor(R.color.white);
            
            chip.setChipBackgroundColor(new ColorStateList(
                    new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                    new int[]{primary, 0xFFF5F5F5}
            ));
            chip.setTextColor(new ColorStateList(
                    new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                    new int[]{white, 0xFF1F2A1F}
            ));
            
            chip.setChipStrokeWidth(0f);
            chip.setShapeAppearanceModel(chip.getShapeAppearanceModel().toBuilder()
                    .setAllCornerSizes(30f).build());
            
            int finalI = i;
            chip.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (isChecked) {
                    selectedQuantity = finalI;
                    updateTotalOccupants();
                    calculateTotal();
                }
            });
            cgUnitQuantity.addView(chip);
            if (i == 1) chip.setChecked(true);
        }
    }

    private String getQuantityLabel(String category) {
        if (category == null || category.isEmpty()) return "Units";
        String cat = category.toLowerCase();
        if (cat.contains("apartment") || cat.contains("hotel") || cat.contains("condo") || 
            cat.contains("resort") || cat.contains("villa")) {
            return "Rooms";
        } else {
            return "Units";
        }
    }

    private void fetchBookedDates() {
        db.collection(FirebaseConstants.COL_BOOKINGS)
                .whereEqualTo("unitId", unitId)
                .whereIn("status", List.of(FirebaseConstants.BOOKING_CONFIRMED, FirebaseConstants.BOOKING_REQUESTED, FirebaseConstants.BOOKING_PENDING_PAYMENT))
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    bookedRanges.clear();
                    for (DocumentSnapshot doc : queryDocumentSnapshots) {
                        Booking b = doc.toObject(Booking.class);
                        if (b != null && b.getStartDate() != null && b.getEndDate() != null) {
                            bookedRanges.add(new Pair<>(b.getStartDate().toDate().getTime(), b.getEndDate().toDate().getTime()));
                        }
                    }
                });
    }

    private void showDatePicker() {
        CalendarConstraints.Builder constraintsBuilder = new CalendarConstraints.Builder();
        
        CalendarConstraints.DateValidator combinedValidator = new CalendarConstraints.DateValidator() {
            @Override
            public boolean isValid(long date) {
                long today = MaterialDatePicker.todayInUtcMilliseconds();
                if (date < today) return false;

                for (Pair<Long, Long> range : bookedRanges) {
                    if (date >= range.first && date <= range.second) {
                        return false;
                    }
                }
                return true;
            }
            @Override public int describeContents() { return 0; }
            @Override public void writeToParcel(android.os.Parcel dest, int flags) {}
        };

        constraintsBuilder.setValidator(combinedValidator);

        MaterialDatePicker<Pair<Long, Long>> picker = MaterialDatePicker.Builder.dateRangePicker()
                .setTitleText("Select Stay Duration")
                .setCalendarConstraints(constraintsBuilder.build())
                .build();

        picker.show(getSupportFragmentManager(), "DATE_PICKER");

        picker.addOnPositiveButtonClickListener(selection -> {
            startDateMillis = selection.first;
            endDateMillis = selection.second;

            for (Pair<Long, Long> range : bookedRanges) {
                if (startDateMillis < range.first && endDateMillis > range.second) {
                    Toast.makeText(this, "Selected range includes booked dates.", Toast.LENGTH_LONG).show();
                    startDateMillis = 0; endDateMillis = 0;
                    tvSelectedDates.setText("Select dates");
                    return;
                }
            }

            SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault());
            sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
            String dateRange = sdf.format(new Date(startDateMillis)) + " - " + sdf.format(new Date(endDateMillis));
            tvSelectedDates.setText(dateRange);

            calculateTotal();
        });
    }

    private void calculateTotal() {
        if (startDateMillis == 0 || endDateMillis == 0) return;

        long diffInMillis = Math.abs(endDateMillis - startDateMillis);
        long nights = TimeUnit.DAYS.convert(diffInMillis, TimeUnit.MILLISECONDS);
        
        if (nights <= 0) nights = 1;

        calculatedTotal = (selectedCategoryPrice * selectedQuantity) * nights;
        updateTotalDisplay();
    }

    private void updateTotalDisplay() {
        if (calculatedTotal <= 0) {
            tvTotalAmount.setText("₱0.00");
            tvPriceBreakdown.setText("Select details to see price");
            return;
        }

        long diffInMillis = Math.abs(endDateMillis - startDateMillis);
        long nights = TimeUnit.DAYS.convert(diffInMillis, TimeUnit.MILLISECONDS);
        if (nights <= 0) nights = 1;

        if (rgPaymentType.getCheckedRadioButtonId() == R.id.rbPartialPayment) {
            TextInputEditText etPartialAmount = findViewById(R.id.etPartialAmount);
            String partialStr = etPartialAmount.getText() != null ? etPartialAmount.getText().toString().trim() : "";
            double partialAmount = 0;
            if (!partialStr.isEmpty()) {
                try {
                    partialAmount = Double.parseDouble(partialStr);
                } catch (NumberFormatException e) {
                    partialAmount = 0;
                }
            }
            
            tvTotalAmount.setText(String.format(Locale.getDefault(), "₱%,.2f", partialAmount));
            tvPriceBreakdown.setText(String.format(Locale.getDefault(), "Total: ₱%,.2f (%d x ₱%,.2f x %d nights)\nBalance Due: ₱%,.2f", 
                    calculatedTotal, selectedQuantity, selectedCategoryPrice, nights, calculatedTotal - partialAmount));
        } else {
            tvTotalAmount.setText(String.format(Locale.getDefault(), "₱%,.2f", calculatedTotal));
            tvPriceBreakdown.setText(String.format(Locale.getDefault(), "%d x ₱%,.2f x %d nights", selectedQuantity, selectedCategoryPrice, nights));
        }
    }

    private void submitBooking() {
        if (startDateMillis == 0 || endDateMillis == 0) {
            Toast.makeText(this, "Please select dates", Toast.LENGTH_SHORT).show();
            return;
        }

        if (selectedCategoryName.isEmpty()) {
            Toast.makeText(this, "Please select a room category", Toast.LENGTH_SHORT).show();
            return;
        }

        int male = getIntFromEditText(etMaleGuests);
        int female = getIntFromEditText(etFemaleGuests);
        int foreigner = getIntFromEditText(etForeignerGuests);
        int totalOccupants = male + female + foreigner;

        if (totalOccupants == 0) {
            Toast.makeText(this, "Please enter number of guests", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Logic Update: Only Male and Female count towards the property's maximum capacity
        int totalToValidate = male + female;
        int maxTotalAllowed = selectedCategoryCapacity * selectedQuantity;
        if (totalToValidate > maxTotalAllowed) {
            Toast.makeText(this, "The number of male/female guests exceeds the allowed capacity (" + maxTotalAllowed + ")", Toast.LENGTH_LONG).show();
            return;
        }

        String country = etForeignerCountry.getText().toString().trim();
        if (foreigner > 0 && country.isEmpty()) {
            etForeignerCountry.setError("Enter country of origin");
            return;
        }

        int selectedPaymentId = rgPaymentMethod.getCheckedRadioButtonId();
        if (selectedPaymentId == -1) {
            Toast.makeText(this, "Please select a payment method", Toast.LENGTH_SHORT).show();
            return;
        }

        if (selectedPaymentId == R.id.rbGCash && proofImageUri == null) {
            Toast.makeText(this, "Please upload proof of payment for GCash", Toast.LENGTH_SHORT).show();
            return;
        }

        int selectedTypeId = rgPaymentType.getCheckedRadioButtonId();
        final String paymentType = (selectedTypeId == R.id.rbPartialPayment) ? "PARTIAL" : "FULL";
        
        double amountPaid = calculatedTotal;
        if (paymentType.equals("PARTIAL")) {
            TextInputEditText etPartialAmount = findViewById(R.id.etPartialAmount);
            String partialStr = etPartialAmount.getText() != null ? etPartialAmount.getText().toString().trim() : "";
            if (partialStr.isEmpty()) {
                Toast.makeText(this, "Please enter partial payment amount", Toast.LENGTH_SHORT).show();
                return;
            }
            amountPaid = Double.parseDouble(partialStr);
            if (amountPaid >= calculatedTotal) {
                Toast.makeText(this, "Partial amount must be less than total", Toast.LENGTH_SHORT).show();
                return;
            }
        }
        
        final double finalAmountPaid = amountPaid;
        final double balance = calculatedTotal - amountPaid;

        // Determine payment details
        String method = "";
        String status = "UNPAID";
        String txnId = null;

        if (selectedPaymentId == R.id.rbGCash) {
            method = "GCASH";
            status = "PAID";
            txnId = "TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        } else if (selectedPaymentId == R.id.rbMaya) {
            method = "MAYA";
            status = "PAID";
            txnId = "TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        } else if (selectedPaymentId == R.id.rbCard) {
            method = "CARD";
            status = "PAID";
            txnId = "TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        } else if (selectedPaymentId == R.id.rbCash) {
            method = "CASH_ON_ARRIVAL";
            status = "UNPAID";
        }

        final String finalPaymentMethod = method;
        final String finalPaymentStatus = status;
        final String finalTransactionId = txnId;

        btnConfirmBooking.setEnabled(false);

        if (selectedPaymentId == R.id.rbGCash && proofImageUri != null) {
            uploadProofOfPayment(proofUrl -> {
                String bookingId = db.collection(FirebaseConstants.COL_BOOKINGS).document().getId();
                saveBookingToFirestore(bookingId, finalPaymentMethod, finalPaymentStatus, finalTransactionId, paymentType, finalAmountPaid, balance, proofUrl);
            });
        } else {
            String bookingId = db.collection(FirebaseConstants.COL_BOOKINGS).document().getId();
            saveBookingToFirestore(bookingId, finalPaymentMethod, finalPaymentStatus, finalTransactionId, paymentType, finalAmountPaid, balance, null);
        }
    }

    private interface OnProofUploadListener {
        void onUploadSuccess(String proofUrl);
    }

    private void uploadProofOfPayment(OnProofUploadListener listener) {
        if (proofImageUri == null) {
            btnConfirmBooking.setEnabled(true);
            return;
        }

        AlertDialog progressDialog = new AlertDialog.Builder(this)
                .setMessage("Uploading proof of payment...")
                .setCancelable(false)
                .show();

        MediaManager.get().upload(proofImageUri)
                .unsigned(CloudinaryManager.UPLOAD_PRESET)
                .option("folder", "proofs")
                .callback(new UploadCallback() {
                    @Override
                    public void onStart(String requestId) {}

                    @Override
                    public void onProgress(String requestId, long bytes, long totalBytes) {}

                    @Override
                    public void onSuccess(String requestId, Map resultData) {
                        if (!isFinishing()) progressDialog.dismiss();
                        String url = (String) resultData.get("secure_url");
                        listener.onUploadSuccess(url);
                    }

                    @Override
                    public void onError(String requestId, ErrorInfo error) {
                        if (!isFinishing()) progressDialog.dismiss();
                        btnConfirmBooking.setEnabled(true);
                        Toast.makeText(BookingFormActivity.this, "Upload Error: " + error.getDescription(), Toast.LENGTH_SHORT).show();
                        Log.e(TAG, "Cloudinary upload error: " + error.getDescription());
                    }

                    @Override
                    public void onReschedule(String requestId, ErrorInfo error) {}
                })
                .dispatch();
    }

    private void saveBookingToFirestore(String bookingId, String paymentMethod, String paymentStatus, 
                                       String transactionId, String paymentType, double amountPaid, 
                                       double balance, String proofUrl) {
        int male = getIntFromEditText(etMaleGuests);
        int female = getIntFromEditText(etFemaleGuests);
        int foreigner = getIntFromEditText(etForeignerGuests);
        int totalOccupants = male + female + foreigner;
        String country = etForeignerCountry.getText().toString().trim();

        Booking booking = new Booking();
        booking.setBookingId(bookingId);
        booking.setUnitId(unitId);
        booking.setOwnerId(ownerId);
        booking.setTenantId(mAuth.getUid());
        booking.setTenantName(tenantName);
        booking.setStartDate(new Timestamp(new Date(startDateMillis)));
        booking.setEndDate(new Timestamp(new Date(endDateMillis)));

        String initialStatus = "UNPAID".equals(paymentStatus) 
                ? FirebaseConstants.BOOKING_PENDING_PAYMENT 
                : FirebaseConstants.BOOKING_REQUESTED;
        booking.setStatus(initialStatus);

        booking.setTotalPrice(calculatedTotal);
        booking.setOccupants(totalOccupants);
        booking.setMaleGuests(male);
        booking.setFemaleGuests(female);
        booking.setForeignerGuests(foreigner);
        booking.setForeignerCountry(country);
        
        booking.setBookedCategory(selectedCategoryName + " (x" + selectedQuantity + ")");
        TextInputEditText etBookingNote = findViewById(R.id.etBookingNote);
        booking.setNote(etBookingNote.getText() != null ? etBookingNote.getText().toString() : "");
        
        booking.setPaymentType(paymentType);
        booking.setAmountPaid(amountPaid);
        booking.setBalance(balance);

        booking.setPaymentMethod(paymentMethod);
        booking.setPaymentStatus(paymentStatus);
        booking.setTransactionId(transactionId);
        booking.setPaymentProof(proofUrl); 

        if ("PAID".equals(paymentStatus)) {
            booking.setPaidAt(Timestamp.now());
        }

        String invoiceId = "INV-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        Invoice invoice = new Invoice();
        invoice.setInvoiceId(invoiceId);
        invoice.setBookingId(bookingId);
        invoice.setTenantId(mAuth.getUid());
        invoice.setTenantName(tenantName);
        invoice.setTenantEmail(tenantEmail);
        invoice.setUnitId(unitId);
        invoice.setUnitTitle(unitTitleStr + " - " + selectedCategoryName + " x" + selectedQuantity);
        invoice.setUnitAddress(unitAddressStr);
        invoice.setCheckInDate(booking.getStartDate());
        invoice.setCheckOutDate(booking.getEndDate());
        invoice.setTotalPrice(calculatedTotal);
        invoice.setAmountPaid(amountPaid);
        invoice.setBalance(balance);
        invoice.setPaymentType(paymentType);
        invoice.setPaymentMethod(paymentMethod);
        invoice.setTransactionId(transactionId);
        invoice.setCreatedAt(Timestamp.now());

        // Create Notification
        Notification notif = new Notification();
        notif.setReceiverId(mAuth.getUid());
        notif.setTitle("Booking Requested");
        notif.setBody("Your request for " + unitTitleStr + " has been sent successfully.");
        notif.setRead(false);
        notif.setTimestamp(Timestamp.now());
        String notifId = db.collection("notifications").document().getId();

        WriteBatch batch = db.batch();
        batch.set(db.collection(FirebaseConstants.COL_BOOKINGS).document(bookingId), booking);
        batch.set(db.collection(FirebaseConstants.COL_INVOICES).document(invoiceId), invoice);
        batch.set(db.collection("notifications").document(notifId), notif);

        batch.commit()
                .addOnSuccessListener(aVoid -> {
                    showSuccessDialog(initialStatus);
                })
                .addOnFailureListener(e -> {
                    btnConfirmBooking.setEnabled(true);
                    Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void showSuccessDialog(String status) {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_booking_success, null);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(view)
                .setCancelable(false)
                .create();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        LottieAnimationView animationView = view.findViewById(R.id.animationSuccess);
        if (animationView != null) {
            animationView.setAnimation(R.raw.celebration);
            animationView.playAnimation();
        }

        TextView tvMessage = view.findViewById(R.id.tvSuccessMessage);
        if (FirebaseConstants.BOOKING_PENDING_PAYMENT.equals(status)) {
            tvMessage.setText("Your booking is pending payment. Please check your 'To Pay' tab for details.");
        } else {
            tvMessage.setText("Your request has been sent to the owner. Please wait for approval in 'For Approval' tab.");
        }

        view.findViewById(R.id.btnViewBookings).setOnClickListener(v -> {
            dialog.dismiss();
            Intent intent = new Intent(this, MainActivity.class);
            intent.putExtra("TARGET_NAV", R.id.nav_bookings);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
        });

        view.findViewById(R.id.btnDone).setOnClickListener(v -> {
            dialog.dismiss();
            finish();
        });

        dialog.show();
    }

    @Override
    public boolean onSupportNavigateUp() {
        supportFinishAfterTransition();
        return true;
    }
}
