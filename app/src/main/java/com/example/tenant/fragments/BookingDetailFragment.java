package com.example.tenant.fragments;

import android.app.Activity;
import android.content.ContentValues;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.CalendarContract;
import android.provider.MediaStore;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.util.Pair;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.target.Target;
import com.bumptech.glide.request.transition.Transition;
import com.cloudinary.android.MediaManager;
import com.cloudinary.android.callback.ErrorInfo;
import com.cloudinary.android.callback.UploadCallback;
import com.example.tenant.ChatActivity;
import com.example.tenant.MainActivity;
import com.example.tenant.R;
import com.example.tenant.models.Booking;
import com.example.tenant.models.RentalUnit;
import com.example.tenant.models.Review;
import com.example.tenant.models.User;
import com.example.tenant.utils.CloudinaryManager;
import com.example.tenant.utils.FirebaseConstants;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.android.material.textfield.TextInputLayout;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.io.IOException;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public class BookingDetailFragment extends Fragment implements OnMapReadyCallback {

    private static final String TAG = "BookingDetail";
    private Booking booking;
    private RentalUnit unit;
    private SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault());
    private FirebaseFirestore db;
    private GoogleMap mMap;
    private ListenerRegistration bookingListener;
    
    private TextView tvStatus, tvDates, tvBasePriceLabel, tvTotal, tvTitle;
    private TextView tvCategory, tvDescription, tvAmenities, tvInclusions, tvAddress, tvOccupants, tvForeigner, tvBaseTotal;
    private ImageView ivImage;
    private LinearLayout layoutManagement;
    private MaterialButton btnRateStay, btnAddToCalendar;
    
    private Uri selectedReviewImageUri;
    private String tenantEmail = "";

    public static BookingDetailFragment newInstance(Booking booking, RentalUnit unit) {
        BookingDetailFragment fragment = new BookingDetailFragment();
        fragment.booking = booking;
        fragment.unit = unit;
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_booking_detail, container, false);

        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).setBottomNavVisibility(false);
        }

        db = FirebaseFirestore.getInstance();
        fetchTenantEmail();

        ImageButton btnBack = view.findViewById(R.id.btnBack);
        ivImage = view.findViewById(R.id.ivDetailUnitImage);
        tvStatus = view.findViewById(R.id.tvDetailStatus);
        tvTitle = view.findViewById(R.id.tvDetailUnitTitle);
        tvCategory = view.findViewById(R.id.tvDetailCategory);
        tvDates = view.findViewById(R.id.tvDetailDates);
        tvBasePriceLabel = view.findViewById(R.id.tvDetailBasePriceLabel);
        tvBaseTotal = view.findViewById(R.id.tvDetailBaseTotal);
        tvTotal = view.findViewById(R.id.tvDetailTotalPrice);
        
        tvDescription = view.findViewById(R.id.tvDetailDescription);
        tvAmenities = view.findViewById(R.id.tvDetailAmenities);
        tvInclusions = view.findViewById(R.id.tvDetailInclusions);
        tvAddress = view.findViewById(R.id.tvDetailAddress);
        tvOccupants = view.findViewById(R.id.tvDetailOccupants);
        tvForeigner = view.findViewById(R.id.tvDetailForeigner);
        
        layoutManagement = view.findViewById(R.id.layoutManagementButtons);
        MaterialButton btnReschedule = view.findViewById(R.id.btnRescheduleBooking);
        MaterialButton btnCancel = view.findViewById(R.id.btnCancelBooking);
        MaterialButton btnDownloadInvoice = view.findViewById(R.id.btnDownloadInvoice);
        MaterialButton btnViewDigitalInvoice = view.findViewById(R.id.btnViewDigitalInvoice);
        btnRateStay = view.findViewById(R.id.btnRateStay);
        btnAddToCalendar = view.findViewById(R.id.btnAddToCalendar);
        MaterialButton btnReport = view.findViewById(R.id.btnReportListing);
        ExtendedFloatingActionButton btnMessage = view.findViewById(R.id.btnMessageOwner);

        SupportMapFragment mapFragment = (SupportMapFragment) getChildFragmentManager()
                .findFragmentById(R.id.mapBookingDetail);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        if (booking != null) {
            startRealtimeBookingUpdates();
            
            if (unit != null) {
                displayUnitData();
            } else if (booking.getUnitId() != null) {
                fetchUnitData(booking.getUnitId());
            }
        }

        btnBack.setOnClickListener(v -> getParentFragmentManager().popBackStack());
        btnCancel.setOnClickListener(v -> showCancelConfirmation());
        btnReschedule.setOnClickListener(v -> showReschedulePicker());
        btnDownloadInvoice.setOnClickListener(v -> generateInvoicePDF());
        btnViewDigitalInvoice.setOnClickListener(v -> showDigitalInvoiceDialog());
        btnRateStay.setOnClickListener(v -> showReviewDialog());
        btnAddToCalendar.setOnClickListener(v -> addToCalendar());
        btnReport.setOnClickListener(v -> showReportDialog());

        btnMessage.setOnClickListener(v -> {
            if (unit != null) {
                Intent intent = new Intent(getActivity(), ChatActivity.class);
                intent.putExtra("OWNER_ID", unit.getOwnerId());
                intent.putExtra("UNIT_ID", unit.getUnitId());
                startActivity(intent);
            }
        });

        return view;
    }

    private void fetchUnitData(String unitId) {
        db.collection(FirebaseConstants.COL_UNITS).document(unitId).get()
                .addOnSuccessListener(doc -> {
                    unit = doc.toObject(RentalUnit.class);
                    if (unit != null && isAdded()) {
                        unit.setUnitId(doc.getId());
                        unit.discoverImages(doc.getData()); // Deep Discovery
                        displayUnitData();
                        updateUI();
                        updateMapLocation();
                    }
                });
    }

    private void displayUnitData() {
        if (unit == null) return;
        tvTitle.setText(unit.getTitle());
        tvCategory.setText(unit.getCategory());
        tvDescription.setText(unit.getDescription());
        tvAddress.setText(unit.getAddress());
        
        if (unit.getAmenities() != null && !unit.getAmenities().isEmpty()) {
            tvAmenities.setText("Amenities: " + String.join(", ", unit.getAmenities()));
            tvAmenities.setVisibility(View.VISIBLE);
        } else {
            tvAmenities.setVisibility(View.GONE);
        }

        if (unit.getInclusions() != null && !unit.getInclusions().isEmpty()) {
            tvInclusions.setText("Inclusions: " + String.join(", ", unit.getInclusions()));
            tvInclusions.setVisibility(View.VISIBLE);
        } else {
            tvInclusions.setVisibility(View.GONE);
        }
        
        String imageUrl = unit.getSafeImageUrl();
        if (imageUrl != null) {
            Glide.with(this)
                    .load(imageUrl)
                    .placeholder(R.mipmap.ic_launcher)
                    .error(R.mipmap.ic_launcher)
                    .centerCrop()
                    .into(ivImage);
        } else {
            ivImage.setImageResource(R.mipmap.ic_launcher);
        }
    }

    private void fetchTenantEmail() {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid != null) {
            db.collection(FirebaseConstants.COL_USERS).document(uid).get()
                    .addOnSuccessListener(doc -> {
                        User user = doc.toObject(User.class);
                        if (user != null) tenantEmail = user.getEmail();
                    });
        }
    }

    private void startRealtimeBookingUpdates() {
        if (booking == null || booking.getBookingId() == null) return;
        bookingListener = db.collection(FirebaseConstants.COL_BOOKINGS)
                .document(booking.getBookingId())
                .addSnapshotListener((value, error) -> {
                    if (error != null) return;
                    if (value != null && value.exists()) {
                        booking = value.toObject(Booking.class);
                        if (booking != null && isAdded()) {
                            updateUI();
                        }
                    }
                });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (bookingListener != null) bookingListener.remove();
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).setBottomNavVisibility(true);
        }
    }

    private void updateUI() {
        if (booking == null) return;
        
        if (booking.getStartDate() != null && booking.getEndDate() != null) {
            String dateRange = sdf.format(booking.getStartDate().toDate()) + " - " + sdf.format(booking.getEndDate().toDate());
            tvDates.setText(dateRange);

            long diff = Math.abs(booking.getEndDate().toDate().getTime() - booking.getStartDate().toDate().getTime());
            long nights = TimeUnit.DAYS.convert(diff, TimeUnit.MILLISECONDS);
            if (nights <= 0) nights = 1;
            
            double baseRate = 0;
            if (unit != null) {
                baseRate = unit.getBasePrice();
                // Attempt to find specific category price if available
                if (booking.getBookedCategory() != null) {
                    List<String> cats = unit.getCategories();
                    List<Double> prices = unit.getCategoryPrices();
                    if (cats != null && prices != null) {
                        for (int i = 0; i < cats.size(); i++) {
                            if (booking.getBookedCategory().contains(cats.get(i))) {
                                baseRate = prices.get(i);
                                break;
                            }
                        }
                    }
                }
                tvBasePriceLabel.setText(String.format(Locale.getDefault(), "₱%,.2f x %d nights", baseRate, nights));
                tvBaseTotal.setText(String.format(Locale.getDefault(), "₱%,.2f", baseRate * nights));
            }
        }

        // Display guest breakdown
        String guestText = String.format(Locale.getDefault(), "%d Male, %d Female", 
                booking.getMaleGuests(), booking.getFemaleGuests());
        tvOccupants.setText(guestText);
        
        if (booking.getForeignerGuests() > 0) {
            tvForeigner.setVisibility(View.VISIBLE);
            String forText = booking.getForeignerGuests() + " Foreigner";
            if (booking.getForeignerCountry() != null && !booking.getForeignerCountry().isEmpty()) {
                forText += " (" + booking.getForeignerCountry() + ")";
            }
            tvForeigner.setText(forText);
        } else {
            tvForeigner.setVisibility(View.GONE);
        }

        tvTotal.setText(String.format(Locale.getDefault(), "₱%,.2f", booking.getTotalPrice()));

        String status = booking.getStatus();
        tvStatus.setText(getFriendlyStatus(status));
        
        setupStatusBadge(status);
    }

    private void setupStatusBadge(String status) {
        if (FirebaseConstants.BOOKING_REQUESTED.equals(status) || FirebaseConstants.BOOKING_CONFIRMED.equals(status) || FirebaseConstants.BOOKING_PENDING_PAYMENT.equals(status)) {
            layoutManagement.setVisibility(View.VISIBLE);
            btnRateStay.setVisibility(View.GONE);
            btnAddToCalendar.setVisibility(FirebaseConstants.BOOKING_CONFIRMED.equals(status) ? View.VISIBLE : View.GONE);
        } else if (FirebaseConstants.BOOKING_COMPLETED.equals(status)) {
            layoutManagement.setVisibility(View.GONE);
            btnRateStay.setVisibility(View.VISIBLE);
            btnAddToCalendar.setVisibility(View.VISIBLE);
        } else {
            layoutManagement.setVisibility(View.GONE);
            btnRateStay.setVisibility(View.GONE);
            btnAddToCalendar.setVisibility(View.GONE);
        }

        if (FirebaseConstants.BOOKING_CONFIRMED.equals(status) || FirebaseConstants.BOOKING_COMPLETED.equals(status)) {
            tvStatus.setTextColor(Color.parseColor("#388E3C"));
            tvStatus.getBackground().setTint(Color.parseColor("#E8F5E9"));
        } else if (FirebaseConstants.BOOKING_CANCELLED.equals(status)) {
            tvStatus.setTextColor(Color.parseColor("#D32F2F"));
            tvStatus.getBackground().setTint(Color.parseColor("#FFEBEE"));
        } else if (FirebaseConstants.BOOKING_PENDING_PAYMENT.equals(status)) {
            tvStatus.setTextColor(Color.parseColor("#1976D2"));
            tvStatus.getBackground().setTint(Color.parseColor("#E3F2FD"));
        } else {
            tvStatus.setTextColor(Color.parseColor("#F57C00"));
            tvStatus.getBackground().setTint(Color.parseColor("#FFF3E0"));
        }
    }

    private String getFriendlyStatus(String status) {
        if (status == null) return "Unknown";
        switch (status) {
            case FirebaseConstants.BOOKING_REQUESTED: return "For Approval";
            case FirebaseConstants.BOOKING_PENDING_PAYMENT: return "To Pay";
            case FirebaseConstants.BOOKING_CONFIRMED: return "Booked";
            case FirebaseConstants.BOOKING_COMPLETED: return "Finished";
            case FirebaseConstants.BOOKING_CANCELLED: return "Cancelled";
            default: return status.replace("_", " ");
        }
    }

    private void addToCalendar() {
        if (booking == null || unit == null) return;
        Intent intent = new Intent(Intent.ACTION_INSERT)
                .setData(CalendarContract.Events.CONTENT_URI)
                .putExtra(CalendarContract.Events.TITLE, "Stay at " + unit.getTitle())
                .putExtra(CalendarContract.Events.DESCRIPTION, "Address: " + unit.getAddress())
                .putExtra(CalendarContract.Events.EVENT_LOCATION, unit.getAddress())
                .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, booking.getStartDate().toDate().getTime())
                .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, booking.getEndDate().toDate().getTime())
                .putExtra(CalendarContract.Events.ACCESS_LEVEL, CalendarContract.Events.ACCESS_PRIVATE)
                .putExtra(CalendarContract.Events.AVAILABILITY, CalendarContract.Events.AVAILABILITY_BUSY);
        startActivity(intent);
    }

    private void generateInvoicePDF() {
        if (booking == null || unit == null) return;
        PdfDocument pdfDocument = new PdfDocument();
        Paint paint = new Paint();
        PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(595, 842, 1).create();
        PdfDocument.Page page = pdfDocument.startPage(pageInfo);
        Canvas canvas = page.getCanvas();

        int x = 40, y = 50;
        paint.setTextSize(24);
        paint.setFakeBoldText(true);
        canvas.drawText("INVOICE", x, y, paint);

        paint.setTextSize(12);
        paint.setFakeBoldText(false);
        y += 40;
        
        String displayTxnId = booking.getTransactionId() != null ? booking.getTransactionId() : "CASH ON ARRIVAL";
        canvas.drawText("REF: " + displayTxnId, x, y, paint);
        
        y += 20;
        String dateIssued = booking.getCreatedAt() != null ? sdf.format(booking.getCreatedAt().toDate()) : sdf.format(new Date());
        canvas.drawText("Date: " + dateIssued, x, y, paint);
        y += 20;

        y += 40;
        paint.setFakeBoldText(true);
        canvas.drawText("Billed To:", x, y, paint);
        paint.setFakeBoldText(false);
        y += 20;
        canvas.drawText(booking.getTenantName() != null ? booking.getTenantName() : "Guest", x, y, paint);
        y += 15;
        canvas.drawText(tenantEmail, x, y, paint);

        y += 40;
        paint.setFakeBoldText(true);
        canvas.drawText("Service Provider:", x, y, paint);
        paint.setFakeBoldText(false);
        y += 20;
        canvas.drawText(unit.getTitle() != null ? unit.getTitle() : "Property", x, y, paint);
        y += 15;
        canvas.drawText(unit.getAddress() != null ? unit.getAddress() : "Address N/A", x, y, paint);

        y += 40;
        paint.setFakeBoldText(true);
        canvas.drawText("Booking Details:", x, y, paint);
        paint.setFakeBoldText(false);
        y += 20;
        if (booking.getStartDate() != null && booking.getEndDate() != null) {
            canvas.drawText("Check-in: " + sdf.format(booking.getStartDate().toDate()), x, y, paint);
            y += 15;
            canvas.drawText("Check-out: " + sdf.format(booking.getEndDate().toDate()), x, y, paint);
        }

        y += 40;
        paint.setFakeBoldText(true);
        canvas.drawText("Charges:", x, y, paint);
        paint.setFakeBoldText(false);
        y += 25;
        
        long nights = 1;
        if (booking.getStartDate() != null && booking.getEndDate() != null) {
            long diff = Math.abs(booking.getEndDate().toDate().getTime() - booking.getStartDate().toDate().getTime());
            nights = TimeUnit.DAYS.convert(diff, TimeUnit.MILLISECONDS);
            if (nights <= 0) nights = 1;
        }
        
        canvas.drawText("Stay Charge (" + nights + " nights)", x, y, paint);
        canvas.drawText("₱" + String.format("%,.2f", booking.getTotalPrice()), 400, y, paint);
        
        y += 35;
        paint.setFakeBoldText(true);
        canvas.drawText("TOTAL AMOUNT PAID", x, y, paint);
        canvas.drawText("₱" + String.format("%,.2f", booking.getTotalPrice()), 400, y, paint);

        y += 40;
        paint.setFakeBoldText(true);
        canvas.drawText("Payment Method:", x, y, paint);
        paint.setFakeBoldText(false);
        y += 20;
        canvas.drawText(booking.getPaymentMethod() != null ? booking.getPaymentMethod() : "GCash / Card", x, y, paint);

        pdfDocument.finishPage(page);

        String fileName = "Invoice_" + (booking.getBookingId() != null && booking.getBookingId().length() >= 6 ? booking.getBookingId().substring(0, 6) : "Unknown") + ".pdf";
        
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContentValues contentValues = new ContentValues();
                contentValues.put(MediaStore.MediaColumns.DISPLAY_NAME, fileName);
                contentValues.put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf");
                contentValues.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);

                Uri uri = requireContext().getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues);
                if (uri != null) {
                    OutputStream outputStream = requireContext().getContentResolver().openOutputStream(uri);
                    pdfDocument.writeTo(outputStream);
                    outputStream.close();
                    Toast.makeText(getContext(), "Invoice downloaded to Downloads folder", Toast.LENGTH_LONG).show();
                }
            }
        } catch (IOException e) {
            Log.e(TAG, "Error generating PDF", e);
        }
        pdfDocument.close();
    }

    private void showDigitalInvoiceDialog() {
        if (booking == null || unit == null) return;
        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_digital_invoice, null);
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        dialog.setContentView(dialogView);

        TextView tvInvNumber = dialogView.findViewById(R.id.tvInvNumber);
        TextView tvInvRef = dialogView.findViewById(R.id.tvInvRef);
        TextView tvInvDate = dialogView.findViewById(R.id.tvInvDate);
        TextView tvInvDue = dialogView.findViewById(R.id.tvInvDue);
        TextView tvBilledName = dialogView.findViewById(R.id.tvInvBilledName);
        TextView tvBilledEmail = dialogView.findViewById(R.id.tvInvBilledEmail);
        TextView tvProviderName = dialogView.findViewById(R.id.tvInvProviderName);
        TextView tvProviderAddress = dialogView.findViewById(R.id.tvInvProviderAddress);
        TextView tvBookingSummary = dialogView.findViewById(R.id.tvInvBookingSummary);
        TextView tvRoomChargeLabel = dialogView.findViewById(R.id.tvInvRoomChargeLabel);
        TextView tvRoomChargeValue = dialogView.findViewById(R.id.tvInvRoomChargeValue);
        TextView tvTotalTop = dialogView.findViewById(R.id.tvInvTotal);
        TextView tvAmountPaid = dialogView.findViewById(R.id.tvInvAmountPaidValue);
        TextView tvTotalBalance = dialogView.findViewById(R.id.tvInvTotalBalance);
        TextView tvPaymentMethod = dialogView.findViewById(R.id.tvInvPaymentMethod);
        MaterialButton btnClose = dialogView.findViewById(R.id.btnCloseInv);

        // Accurate Invoice Details
        if (tvInvNumber != null) tvInvNumber.setText("Invoice Overview");
        
        String displayTxnId = booking.getTransactionId() != null ? booking.getTransactionId() : "CASH ON ARRIVAL";
        tvInvRef.setText(displayTxnId);
        
        String dateIssued = booking.getCreatedAt() != null ? sdf.format(booking.getCreatedAt().toDate()) : sdf.format(new Date());
        tvInvDate.setText(dateIssued);
        
        if (booking.getStartDate() != null) tvInvDue.setText(sdf.format(booking.getStartDate().toDate()));

        tvBilledName.setText(booking.getTenantName() != null ? booking.getTenantName() : "Guest");
        tvBilledEmail.setText(tenantEmail);
        tvProviderName.setText(unit.getTitle() != null ? unit.getTitle() : "Property");
        tvProviderAddress.setText(unit.getAddress() != null ? unit.getAddress() : "Address N/A");

        long nights = 1;
        if (booking.getStartDate() != null && booking.getEndDate() != null) {
            long diff = Math.abs(booking.getEndDate().toDate().getTime() - booking.getStartDate().toDate().getTime());
            nights = TimeUnit.DAYS.convert(diff, TimeUnit.MILLISECONDS);
            if (nights <= 0) nights = 1;
            tvBookingSummary.setText(String.format(Locale.getDefault(), "Check-in: %s\nCheck-out: %s\nNights: %d",
                    sdf.format(booking.getStartDate().toDate()), sdf.format(booking.getEndDate().toDate()), nights));
        }

        tvTotalTop.setText(String.format(Locale.getDefault(), "₱%,.2f", booking.getTotalPrice()));
        
        // Use paid amount for summary
        if (tvAmountPaid != null) tvAmountPaid.setText(String.format(Locale.getDefault(), "₱%,.2f", booking.getAmountPaid()));
        if (tvTotalBalance != null) tvTotalBalance.setText(String.format(Locale.getDefault(), "₱%,.2f", booking.getBalance()));
        
        tvPaymentMethod.setText("Method: " + (booking.getPaymentMethod() != null ? booking.getPaymentMethod() : "GCash / Maya"));

        MaterialButton btnViewProof = dialogView.findViewById(R.id.btnViewPaymentProof);
        if (btnViewProof != null) {
            if (booking.getPaymentProof() != null && !booking.getPaymentProof().isEmpty()) {
                btnViewProof.setVisibility(View.VISIBLE);
                btnViewProof.setOnClickListener(v -> {
                    showProofImageDialog(booking.getPaymentProof());
                });
            } else {
                btnViewProof.setVisibility(View.GONE);
            }
        }

        btnClose.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    private void showProofImageDialog(String imageUrl) {
        if (imageUrl == null || imageUrl.isEmpty()) return;
        
        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_view_proof, null);
        ImageView imageView = dialogView.findViewById(R.id.ivProofImage);
        CircularProgressIndicator progress = dialogView.findViewById(R.id.progressProof);
        MaterialButton btnDownload = dialogView.findViewById(R.id.btnDownloadProof);

        AlertDialog dialog = new AlertDialog.Builder(requireContext(), android.R.style.Theme_Material_Light_Dialog_NoActionBar_MinWidth)
                .setView(dialogView)
                .create();

        Glide.with(this)
                .asBitmap()
                .load(imageUrl)
                .listener(new RequestListener<Bitmap>() {
                    @Override
                    public boolean onLoadFailed(@Nullable GlideException e, Object model, Target<Bitmap> target, boolean isFirstResource) {
                        progress.setVisibility(View.GONE);
                        Toast.makeText(getContext(), "Failed to load image", Toast.LENGTH_SHORT).show();
                        return false;
                    }

                    @Override
                    public boolean onResourceReady(Bitmap resource, Object model, Target<Bitmap> target, DataSource dataSource, boolean isFirstResource) {
                        progress.setVisibility(View.GONE);
                        btnDownload.setOnClickListener(v -> saveImageToGallery(resource));
                        return false;
                    }
                })
                .into(imageView);

        dialog.show();
    }

    private void saveImageToGallery(Bitmap bitmap) {
        String fileName = "PaymentProof_" + System.currentTimeMillis() + ".jpg";
        OutputStream fos;
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContentValues contentValues = new ContentValues();
                contentValues.put(MediaStore.MediaColumns.DISPLAY_NAME, fileName);
                contentValues.put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg");
                contentValues.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES);
                Uri imageUri = requireContext().getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues);
                fos = requireContext().getContentResolver().openOutputStream(imageUri);
            } else {
                String imagesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES).toString();
                java.io.File image = new java.io.File(imagesDir, fileName);
                fos = new java.io.FileOutputStream(image);
            }
            bitmap.compress(Bitmap.CompressFormat.JPEG, 100, fos);
            fos.close();
            Toast.makeText(getContext(), "Image saved to gallery", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Log.e(TAG, "Error saving image", e);
            Toast.makeText(getContext(), "Error saving image", Toast.LENGTH_SHORT).show();
        }
    }

    private void showReviewDialog() {
        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_review, null);
        RatingBar ratingBar = dialogView.findViewById(R.id.ratingBar);
        TextInputEditText etComment = dialogView.findViewById(R.id.etReviewComment);
        LinearLayout layoutAddPhoto = dialogView.findViewById(R.id.layoutAddPhoto);

        layoutAddPhoto.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_PICK);
            intent.setType("image/*");
            imagePickerLauncher.launch(intent);
        });

        new AlertDialog.Builder(requireContext())
                .setView(dialogView)
                .setPositiveButton("Submit Review", (dialog, which) -> {
                    float rating = ratingBar.getRating();
                    String comment = etComment.getText().toString().trim();
                    if (rating > 0) submitReview(rating, comment);
                    else Toast.makeText(getContext(), "Please provide a rating", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private final ActivityResultLauncher<Intent> imagePickerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    selectedReviewImageUri = result.getData().getData();
                    Toast.makeText(getContext(), "Photo attached", Toast.LENGTH_SHORT).show();
                }
            }
    );

    private void submitReview(float rating, String comment) {
        if (selectedReviewImageUri != null) {
            MediaManager.get().upload(selectedReviewImageUri)
                    .unsigned(CloudinaryManager.UPLOAD_PRESET)
                    .callback(new UploadCallback() {
                        @Override
                        public void onSuccess(String requestId, Map resultData) {
                            String imageUrl = (String) resultData.get("secure_url");
                            List<String> images = new ArrayList<>();
                            images.add(imageUrl);
                            saveReviewToFirestore(rating, comment, images);
                        }
                        @Override public void onStart(String requestId) {}
                        @Override public void onProgress(String requestId, long bytes, long totalBytes) {}
                        @Override public void onError(String requestId, ErrorInfo error) {
                            saveReviewToFirestore(rating, comment, null);
                        }
                        @Override public void onReschedule(String requestId, ErrorInfo error) {}
                    }).dispatch();
        } else {
            saveReviewToFirestore(rating, comment, null);
        }
    }

    private void saveReviewToFirestore(float rating, String comment, List<String> images) {
        Review review = new Review();
        review.setUnitId(unit.getUnitId());
        review.setTenantId(FirebaseAuth.getInstance().getUid());
        review.setRating(rating);
        review.setComment(comment);
        review.setImageUrls(images);
        review.setCreatedAt(Timestamp.now());

        db.collection("reviews").add(review)
                .addOnSuccessListener(doc -> {
                    Toast.makeText(getContext(), "Thank you for your review!", Toast.LENGTH_SHORT).show();
                    updateUnitRating(rating);
                });
    }

    private void updateUnitRating(float newRating) {
        if (unit == null) return;
        db.collection(FirebaseConstants.COL_UNITS).document(unit.getUnitId())
                .update("rating", FieldValue.increment(newRating),
                        "reviewCount", FieldValue.increment(1));
    }

    private void showReportDialog() {
        String[] reasons = {"Inaccurate description", "Safety concerns", "Fraudulent listing", "Poor communication", "Other"};
        new AlertDialog.Builder(requireContext())
                .setTitle("Report Listing")
                .setItems(reasons, (dialog, which) -> submitReport(reasons[which]))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void submitReport(String reason) {
        if (unit == null) return;
        Map<String, Object> report = new HashMap<>();
        report.put("unitId", unit.getUnitId());
        report.put("reporterId", FirebaseAuth.getInstance().getUid());
        report.put("reason", reason);
        report.put("timestamp", Timestamp.now());
        report.put("status", "OPEN");

        db.collection(FirebaseConstants.COL_REPORTS).add(report)
                .addOnSuccessListener(doc -> Toast.makeText(getContext(), "Listing reported.", Toast.LENGTH_LONG).show());
    }

    private void showReschedulePicker() {
        MaterialDatePicker<Pair<Long, Long>> picker = MaterialDatePicker.Builder.dateRangePicker()
                .setTitleText("Select New Dates").build();
        picker.show(getChildFragmentManager(), "RESCHEDULE_PICKER");
        picker.addOnPositiveButtonClickListener(selection -> {
            long diff = Math.abs(selection.second - selection.first);
            long nights = TimeUnit.DAYS.convert(diff, TimeUnit.MILLISECONDS);
            if (nights <= 0) nights = 1;
            double baseRate = unit.getBasePrice();
            // Attempt to find specific category price if available
            if (booking.getBookedCategory() != null) {
                List<String> cats = unit.getCategories();
                List<Double> prices = unit.getCategoryPrices();
                if (cats != null && prices != null) {
                    for (int i = 0; i < cats.size(); i++) {
                        if (booking.getBookedCategory().contains(cats.get(i))) {
                            baseRate = prices.get(i);
                            break;
                        }
                    }
                }
            }
            double newTotal = baseRate * nights;
            updateBookingInFirestore(selection.first, selection.second, newTotal);
        });
    }

    private void updateBookingInFirestore(long start, long end, double total) {
        db.collection(FirebaseConstants.COL_BOOKINGS)
                .document(booking.getBookingId())
                .update("startDate", new Timestamp(new Date(start)), "endDate", new Timestamp(new Date(end)),
                    "totalPrice", total, "status", FirebaseConstants.BOOKING_REQUESTED)
                .addOnSuccessListener(aVoid -> Toast.makeText(getContext(), "Booking rescheduled!", Toast.LENGTH_SHORT).show());
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mMap = googleMap;
        updateMapLocation();
    }

    private void updateMapLocation() {
        if (mMap != null && unit != null) {
            LatLng location = new LatLng(unit.getLatitude() != 0 ? unit.getLatitude() : 14.5995, unit.getLongitude() != 0 ? unit.getLongitude() : 120.9842);
            mMap.clear();
            mMap.addMarker(new MarkerOptions().position(location).title(unit.getTitle()));
            mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(location, 14f));
            mMap.getUiSettings().setZoomControlsEnabled(true);
        }
    }

    private void showCancelConfirmation() {
        new AlertDialog.Builder(requireContext())
                .setTitle("Cancel Booking")
                .setMessage("Are you sure?")
                .setPositiveButton("Yes, Cancel", (dialog, which) -> performCancellation())
                .setNegativeButton("No", null)
                .show();
    }

    private void performCancellation() {
        db.collection(FirebaseConstants.COL_BOOKINGS)
                .document(booking.getBookingId())
                .update("status", FirebaseConstants.BOOKING_CANCELLED)
                .addOnSuccessListener(aVoid -> {
                    if (getContext() != null) {
                        Toast.makeText(getContext(), "Booking cancelled", Toast.LENGTH_SHORT).show();
                    }
                });
    }
}
