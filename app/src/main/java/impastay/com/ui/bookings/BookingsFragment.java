package impastay.com.ui.bookings;

import android.app.Dialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentChange;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.firestore.WriteBatch;
import com.prolificinteractive.materialcalendarview.CalendarDay;
import com.prolificinteractive.materialcalendarview.MaterialCalendarView;
import impastay.com.R;
import impastay.com.core.constants.FirestoreContract;
import impastay.com.core.models.Booking;
import impastay.com.core.models.Invoice;
import impastay.com.core.utils.NotificationHelper;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public class BookingsFragment extends Fragment implements BookingsAdapter.OnBookingClickListener {

    private static final String TAG = "BookingsFragment";
    private RecyclerView rvBookings, rvCalendarBookings;
    private ProgressBar progressBar;
    private View tvEmpty;
    private TextView tvSelectedDate;
    private View layoutList, layoutCalendar;
    private MaterialCalendarView calendarView;
    private ChipGroup chipGroupFilter;
    private FirebaseFirestore db;
    private String ownerId;
    
    private List<Booking> masterBookings = new ArrayList<>();
    private List<Booking> filteredBookings = new ArrayList<>();
    
    private String currentFilter = "ALL";
    private ListenerRegistration globalListener, listListener;
    private SimpleDateFormat dateFormat = new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault());
    private NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(new Locale("en", "PH"));
    private boolean isInitialLoad = true;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_bookings, container, false);

        db = FirebaseFirestore.getInstance();
        ownerId = FirebaseAuth.getInstance().getUid();

        rvBookings = view.findViewById(R.id.rvBookings);
        rvCalendarBookings = view.findViewById(R.id.rvCalendarBookings);
        progressBar = view.findViewById(R.id.progressBar);
        tvEmpty = view.findViewById(R.id.tvEmpty);
        tvSelectedDate = view.findViewById(R.id.tvSelectedDate);
        layoutList = view.findViewById(R.id.layoutList);
        layoutCalendar = view.findViewById(R.id.layoutCalendar);
        calendarView = view.findViewById(R.id.calendarView);
        chipGroupFilter = view.findViewById(R.id.chipGroupFilter);

        rvBookings.setLayoutManager(new LinearLayoutManager(getContext()));
        rvCalendarBookings.setLayoutManager(new LinearLayoutManager(getContext()));

        setupToggle(view);
        setupFilter();
        setupCalendar();
        
        loadMasterData(); 
        loadFilteredList();

        return view;
    }

    private void setupFilter() {
        chipGroupFilter.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int checkedId = checkedIds.get(0);
            if (checkedId == R.id.chipAll) currentFilter = "ALL";
            else if (checkedId == R.id.chipRequested) currentFilter = "REQUESTED";
            else if (checkedId == R.id.chipPendingPayment) currentFilter = "PENDING_PAYMENT";
            else if (checkedId == R.id.chipConfirmed) currentFilter = "CONFIRMED";
            else if (checkedId == R.id.chipCompleted) currentFilter = "COMPLETED";
            else if (checkedId == R.id.chipCancelled) currentFilter = "CANCELLED";
            
            loadFilteredList();
        });
    }

    private void loadMasterData() {
        if (ownerId == null) return;
        globalListener = db.collection(FirestoreContract.COLLECTION_BOOKINGS)
                .whereEqualTo(FirestoreContract.FIELD_OWNER_ID, ownerId)
                .addSnapshotListener((value, error) -> {
                    if (value != null) {
                        boolean hasNewBooking = false;
                        for (DocumentChange dc : value.getDocumentChanges()) {
                            if (dc.getType() == DocumentChange.Type.ADDED && !isInitialLoad) {
                                hasNewBooking = true;
                                Booking newBooking = dc.getDocument().toObject(Booking.class);
                                NotificationHelper.showLocalNotification(requireContext(), 
                                    "New Booking Received!", 
                                    "You have a new reservation request from " + newBooking.getResolvedGuestName());
                                break;
                            }
                        }

                        if (hasNewBooking) {
                            playNotificationSound();
                        }

                        masterBookings.clear();
                        for (DocumentSnapshot doc : value.getDocuments()) {
                            Booking b = doc.toObject(Booking.class);
                            if (b != null) { b.id = doc.getId(); masterBookings.add(b); }
                        }
                        updateCalendarHighlights();
                        isInitialLoad = false;
                    }
                });
    }

    private void playNotificationSound() {
        try {
            Uri notification = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
            Ringtone r = RingtoneManager.getRingtone(getContext(), notification);
            r.play();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void loadFilteredList() {
        if (ownerId == null) return;
        if (listListener != null) listListener.remove();

        progressBar.setVisibility(View.VISIBLE);
        
        String collectionPath = FirestoreContract.COLLECTION_BOOKINGS;
        List<String> statuses = null;
        
        switch (currentFilter) {
            case "REQUESTED":
                statuses = Arrays.asList(FirestoreContract.STATUS_BOOKING_PENDING, "REQUESTED");
                break;
            case "PENDING_PAYMENT":
                statuses = Arrays.asList(FirestoreContract.STATUS_BOOKING_APPROVED);
                break;
            case "CONFIRMED":
                statuses = Arrays.asList(FirestoreContract.STATUS_BOOKING_CONFIRMED, FirestoreContract.STATUS_BOOKING_CHECKED_IN);
                break;
            case "COMPLETED":
                statuses = Arrays.asList(FirestoreContract.STATUS_BOOKING_COMPLETED, "CHECKED_OUT");
                break;
            case "CANCELLED":
                statuses = Arrays.asList(FirestoreContract.STATUS_BOOKING_CANCELLED, FirestoreContract.STATUS_BOOKING_REJECTED);
                break;
            default: // ALL
                statuses = null;
                break;
        }

        Query query = db.collection(collectionPath).whereEqualTo(FirestoreContract.FIELD_OWNER_ID, ownerId);
        if (statuses != null) {
            query = query.whereIn(FirestoreContract.FIELD_STATUS, statuses);
        }

        listListener = query.addSnapshotListener((value, error) -> {
            if (!isAdded()) return;
            progressBar.setVisibility(View.GONE);
            if (value != null) {
                filteredBookings.clear();
                for (DocumentSnapshot doc : value.getDocuments()) {
                    Booking b = doc.toObject(Booking.class);
                    if (b != null) { b.id = doc.getId(); filteredBookings.add(b); }
                }
                updateListView();
            }
        });
    }

    private void updateListView() {
        if (filteredBookings.isEmpty()) {
            tvEmpty.setVisibility(View.VISIBLE);
            rvBookings.setVisibility(View.GONE);
        } else {
            tvEmpty.setVisibility(View.GONE);
            rvBookings.setVisibility(View.VISIBLE);
            rvBookings.setAdapter(new BookingsAdapter(filteredBookings, this));
        }
    }

    @Override
    public void onBookingClick(Booking booking) { showInvoiceDialog(booking); }

    @Override
    public void onBookingLongClick(Booking booking) {
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_manage_booking, null);
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext(), R.style.BottomSheetDialogTheme);
        dialog.setContentView(dialogView);

        TextView tvGuest = dialogView.findViewById(R.id.tvManageGuest);
        TextView tvUnit = dialogView.findViewById(R.id.tvManageUnit);
        View btnCancel = dialogView.findViewById(R.id.btnOptionCancel);
        View btnDelete = dialogView.findViewById(R.id.btnOptionDelete);

        tvGuest.setText("Guest: " + booking.getResolvedGuestName());
        tvUnit.setText("Unit: " + (booking.unitTitle != null ? booking.unitTitle : "Property Unit"));

        btnCancel.setOnClickListener(v -> {
            dialog.dismiss();
            onCancelBookingClick(booking);
        });

        btnDelete.setOnClickListener(v -> {
            dialog.dismiss();
            showDeleteConfirmation(booking);
        });

        dialog.show();
    }

    private void showDeleteConfirmation(Booking booking) {
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_delete_confirmation, null);
        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
            .setView(dialogView)
            .setCancelable(true)
            .create();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        dialogView.findViewById(R.id.btnConfirmDelete).setOnClickListener(v -> {
            dialog.dismiss();
            deleteBookingRecord(booking);
        });

        dialogView.findViewById(R.id.btnCancelDelete).setOnClickListener(v -> dialog.dismiss());

        dialog.show();
    }

    private void deleteBookingRecord(Booking booking) {
        String[] collections = {
            FirestoreContract.COLLECTION_BOOKINGS,
            FirestoreContract.COLLECTION_BOOKINGS_APPROVAL,
            FirestoreContract.COLLECTION_BOOKINGS_TO_PAY,
            FirestoreContract.COLLECTION_BOOKINGS_BOOKED,
            FirestoreContract.COLLECTION_BOOKINGS_HISTORY
        };

        WriteBatch batch = db.batch();
        for (String coll : collections) {
            batch.delete(db.collection(coll).document(booking.id));
        }

        batch.commit().addOnSuccessListener(aVoid -> {
            if (isAdded()) {
                showSuccessDialog("Deleted Successfully", "The booking record has been permanently removed.");
            }
        }).addOnFailureListener(e -> {
            if (isAdded()) {
                Toast.makeText(getContext(), "Error deleting: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showSuccessDialog(String title, String message) {
        if (!isAdded()) return;
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_success, null);
        TextView tvTitle = dialogView.findViewById(R.id.tvSuccessTitle);
        TextView tvMsg = dialogView.findViewById(R.id.tvSuccessMessage);
        
        tvTitle.setText(title);
        tvMsg.setText(message);

        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
            .setView(dialogView)
            .setCancelable(false)
            .create();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        dialogView.findViewById(R.id.btnSuccessDone).setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    private void showInvoiceDialog(Booking booking) {
        db.collection(FirestoreContract.COLLECTION_INVOICES).document(booking.id).get()
            .addOnSuccessListener(doc -> {
                if (doc.exists()) displayInvoiceDialog(booking, doc.toObject(Invoice.class));
                else {
                    db.collection(FirestoreContract.COLLECTION_INVOICES).whereEqualTo("bookingId", booking.id).limit(1).get()
                        .addOnSuccessListener(snaps -> {
                            if (!snaps.isEmpty()) displayInvoiceDialog(booking, snaps.getDocuments().get(0).toObject(Invoice.class));
                            else displayInvoiceDialog(booking, null);
                        });
                }
            });
    }

    private void displayInvoiceDialog(Booking booking, Invoice invoice) {
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_invoice, null);
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext(), R.style.BottomSheetDialogTheme);
        dialog.setContentView(dialogView);

        // Header and Status
        TextView tvStatusBadge = dialogView.findViewById(R.id.tvInvStatusBadge);
        
        // Invoice Info
        TextView tvInvNumber = dialogView.findViewById(R.id.tvInvNumber);
        TextView tvInvTransactionId = dialogView.findViewById(R.id.tvInvTransactionId);
        TextView tvInvDateIssued = dialogView.findViewById(R.id.tvInvDateIssued);
        TextView tvInvDueDate = dialogView.findViewById(R.id.tvInvDueDate);

        // Customer & Property
        TextView tvCustomerName = dialogView.findViewById(R.id.tvInvCustomerName);
        TextView tvCustomerEmail = dialogView.findViewById(R.id.tvInvCustomerEmail);
        TextView tvPropertyName = dialogView.findViewById(R.id.tvInvPropertyName);
        TextView tvPropertyAddress = dialogView.findViewById(R.id.tvInvPropertyAddress);

        // Demographics
        TextView tvFemale = dialogView.findViewById(R.id.tvInvFemaleCount);
        TextView tvMale = dialogView.findViewById(R.id.tvInvMaleCount);
        TextView tvForeigner = dialogView.findViewById(R.id.tvInvForeignerCount);

        // Summary
        TextView tvUnitType = dialogView.findViewById(R.id.tvInvUnitType);
        TextView tvCheckInSum = dialogView.findViewById(R.id.tvInvCheckInSum);
        TextView tvCheckOutSum = dialogView.findViewById(R.id.tvInvCheckOutSum);
        TextView tvNightsSum = dialogView.findViewById(R.id.tvInvNightsSum);
        TextView tvCalculation = dialogView.findViewById(R.id.tvInvCalculation);
        TextView tvBaseAmount = dialogView.findViewById(R.id.tvInvBaseAmount);
        TextView tvPaidAmount = dialogView.findViewById(R.id.tvInvPaidAmount);
        TextView tvTotalDue = dialogView.findViewById(R.id.tvInvTotalDue);
        TextView tvPaymentMethod = dialogView.findViewById(R.id.tvInvPaymentMethod);

        MaterialButton btnDownload = dialogView.findViewById(R.id.btnDownloadPdf);
        MaterialButton btnConfirm = dialogView.findViewById(R.id.btnDialogConfirm);
        MaterialButton btnViewProof = dialogView.findViewById(R.id.btnViewProof);

        // Populate Data
        String resolvedStatus = "UNPAID";
        if (booking.paymentStatus != null && !booking.paymentStatus.isEmpty()) resolvedStatus = booking.paymentStatus;
        else if (invoice != null) resolvedStatus = invoice.getResolvedStatus();
        tvStatusBadge.setText(resolvedStatus.toUpperCase());
        if ("PAID".equalsIgnoreCase(resolvedStatus)) {
            tvStatusBadge.setBackgroundTintList(android.content.res.ColorStateList.valueOf(requireContext().getColor(R.color.accentColor)));
            tvStatusBadge.setTextColor(requireContext().getColor(R.color.primaryColor));
        } else {
            tvStatusBadge.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#FFF0F0")));
            tvStatusBadge.setTextColor(Color.RED);
        }

        // FORMATTED INVOICE NUMBER
        Calendar cal = Calendar.getInstance();
        if (booking.getResolvedStartDate() != null) cal.setTime(booking.getResolvedStartDate());
        int year = cal.get(Calendar.YEAR);
        String rawCode = (booking.bookingId != null && !booking.bookingId.isEmpty()) ? booking.bookingId : (booking.id != null ? booking.id : "XXXXXX");
        tvInvNumber.setText("INV-" + year + "-" + rawCode.substring(0, Math.min(rawCode.length(), 6)).toUpperCase());
        
        tvInvTransactionId.setText(booking.transactionId != null ? booking.transactionId : "N/A");
        tvInvDateIssued.setText(booking.createdAt != null ? dateFormat.format(booking.createdAt) : dateFormat.format(new Date()));
        tvInvDueDate.setText(booking.endDate != null ? dateFormat.format(booking.endDate) : "N/A");

        tvCustomerName.setText(booking.getResolvedGuestName());
        tvPropertyName.setText(booking.unitTitle != null ? booking.unitTitle : "Property Unit");

        // Demographics Data
        int f = booking.getResolvedFemaleCount();
        int m = booking.getResolvedMaleCount();
        int forgn = booking.getResolvedForeignerCount();
        
        tvFemale.setText(String.valueOf(f));
        tvMale.setText(String.valueOf(m));
        tvForeigner.setText(String.valueOf(forgn));

        // Summary Details
        tvUnitType.setText(booking.unitTitle != null ? booking.unitTitle : "Reservation");
        
        Date start = booking.getResolvedStartDate();
        Date end = booking.getResolvedEndDate();
        tvCheckInSum.setText("Check-in: " + (start != null ? dateFormat.format(start) : "N/A"));
        tvCheckOutSum.setText("Check-Out: " + (end != null ? dateFormat.format(end) : "N/A"));

        if (start != null && end != null) {
            long diffInMs = Math.abs(end.getTime() - start.getTime());
            long days = TimeUnit.DAYS.convert(diffInMs, TimeUnit.MILLISECONDS);
            if (days == 0) days = 1;
            tvNightsSum.setText("Nights: " + days);
            
            double totalAmt = booking.getResolvedAmount();
            double ratePerDay = totalAmt / days;
            tvCalculation.setText(days + " night(s) x " + currencyFormat.format(ratePerDay));
            tvBaseAmount.setText(currencyFormat.format(totalAmt));
        }

        double paid = booking.amountPaid;
        tvPaidAmount.setText(currencyFormat.format(paid));
        double totalDue = booking.getResolvedAmount() - paid;
        tvTotalDue.setText(currencyFormat.format(totalDue > 0 ? totalDue : 0));
        tvPaymentMethod.setText(booking.paymentMethod != null ? booking.paymentMethod : "N/A");

        // Fetch extra info (Email and Address)
        if (booking.tenantId != null) {
            db.collection(FirestoreContract.COLLECTION_USERS).document(booking.tenantId).get()
                .addOnSuccessListener(doc -> { if (doc.exists() && isAdded()) tvCustomerEmail.setText(doc.getString("email")); });
        }
        if (booking.unitId != null) {
            db.collection(FirestoreContract.COLLECTION_UNITS).document(booking.unitId).get()
                .addOnSuccessListener(doc -> { if (doc.exists() && isAdded()) tvPropertyAddress.setText(doc.getString("address")); });
        }

        if ("PENDING".equalsIgnoreCase(booking.status) || "REQUESTED".equalsIgnoreCase(booking.status)) btnConfirm.setVisibility(View.VISIBLE);
        else btnConfirm.setVisibility(View.GONE);

        // Logic for Proof of Payment Button
        if (booking.paymentProof != null && !booking.paymentProof.isEmpty()) {
            btnViewProof.setVisibility(View.VISIBLE);
            btnViewProof.setOnClickListener(v -> showImagePreview(booking.paymentProof));
        } else {
            btnViewProof.setVisibility(View.GONE);
        }

        btnConfirm.setOnClickListener(v -> { dialog.dismiss(); onQuickConfirmClick(booking); });
        btnDownload.setOnClickListener(v -> Toast.makeText(getContext(), "Generating PDF...", Toast.LENGTH_SHORT).show());
        
        dialog.show();
    }

    private void showImagePreview(String imageUrl) {
        Dialog dialog = new Dialog(requireContext(), android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        dialog.setContentView(R.layout.dialog_image_preview);

        ImageView ivPreview = dialog.findViewById(R.id.ivPreview);
        ProgressBar pb = dialog.findViewById(R.id.pbPreview);
        View btnClose = dialog.findViewById(R.id.btnClosePreview);

        pb.setVisibility(View.VISIBLE);
        Glide.with(this)
                .load(imageUrl)
                .into(new CustomTarget<Drawable>() {
                    @Override
                    public void onResourceReady(@NonNull Drawable resource, @Nullable Transition<? super Drawable> transition) {
                        pb.setVisibility(View.GONE);
                        ivPreview.setImageDrawable(resource);
                    }

                    @Override
                    public void onLoadCleared(@Nullable Drawable placeholder) {}
                    
                    @Override
                    public void onLoadFailed(@Nullable Drawable errorDrawable) {
                        pb.setVisibility(View.GONE);
                        Toast.makeText(getContext(), "Failed to load image", Toast.LENGTH_SHORT).show();
                    }
                });

        btnClose.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    @Override public void onQuickConfirmClick(Booking booking) {
        new MaterialAlertDialogBuilder(requireContext())
            .setTitle("Confirm Booking?")
            .setMessage("This will move the reservation to the Confirmed section.")
            .setPositiveButton("Yes, confirm", (dialog, which) -> {
                updateBookingStatus(booking, "CONFIRMED", "Booking Confirmed", null);
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    @Override public void onDownloadInvoiceClick(Booking booking) { Toast.makeText(getContext(), "Preparing PDF...", Toast.LENGTH_SHORT).show(); }

    private void setupToggle(View view) {
        MaterialButtonToggleGroup toggleGroup = view.findViewById(R.id.toggleGroup);
        toggleGroup.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                if (checkedId == R.id.btnListView) { layoutList.setVisibility(View.VISIBLE); layoutCalendar.setVisibility(View.GONE); }
                else { layoutList.setVisibility(View.GONE); layoutCalendar.setVisibility(View.VISIBLE); }
            }
        });
    }

    private void setupCalendar() {
        calendarView.setOnDateChangedListener((widget, date, selected) -> {
            Calendar cal = Calendar.getInstance();
            cal.set(date.getYear(), date.getMonth() - 1, date.getDay(), 0, 0, 0);
            cal.set(Calendar.MILLISECOND, 0);
            tvSelectedDate.setText("Bookings for " + date.getDay() + "/" + date.getMonth() + "/" + date.getYear());
            filterBookingsByDate(cal.getTime());
        });
    }

    private void updateCalendarHighlights() {
        HashSet<CalendarDay> pendingDates = new HashSet<>();
        HashSet<CalendarDay> approvedDates = new HashSet<>();
        for (Booking b : masterBookings) {
            Date start = b.getResolvedStartDate(); Date end = b.getResolvedEndDate();
            if (start == null || end == null) continue;
            List<CalendarDay> range = getCalendarDayRange(start, end);
            String status = b.status != null ? b.status.toUpperCase() : "";
            if ("PENDING".equals(status) || "REQUESTED".equals(status)) pendingDates.addAll(range);
            else if ("APPROVED".equals(status) || "CONFIRMED".equals(status) || "CHECKED_IN".equals(status)) approvedDates.addAll(range);
        }
        calendarView.removeDecorators();
        calendarView.addDecorator(new EventDecorator(Color.parseColor("#FFB01F"), pendingDates)); 
        calendarView.addDecorator(new EventDecorator(Color.parseColor("#4CAF50"), approvedDates)); 
    }

    private List<CalendarDay> getCalendarDayRange(Date start, Date end) {
        List<CalendarDay> dates = new ArrayList<>();
        Calendar calendar = Calendar.getInstance(); calendar.setTime(start);
        Calendar endCal = Calendar.getInstance(); endCal.setTime(end);
        while (!calendar.after(endCal)) {
            dates.add(CalendarDay.from(calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH) + 1, calendar.get(Calendar.DAY_OF_MONTH)));
            calendar.add(Calendar.DAY_OF_MONTH, 1);
        }
        return dates;
    }

    private void filterBookingsByDate(Date date) {
        List<Booking> filtered = new ArrayList<>();
        Calendar cal1 = Calendar.getInstance(); cal1.setTime(date);
        for (Booking b : masterBookings) {
            Date start = b.getResolvedStartDate(); Date end = b.getResolvedEndDate();
            if (start == null || end == null) continue;
            Calendar sCal = Calendar.getInstance(); sCal.setTime(start);
            Calendar eCal = Calendar.getInstance(); eCal.setTime(end);
            if (!cal1.before(sCal) && !cal1.after(eCal)) filtered.add(b);
        }
        rvCalendarBookings.setAdapter(new BookingsAdapter(filtered, this));
    }

    @Override public void onAcceptClick(Booking booking) {
        new MaterialAlertDialogBuilder(requireContext())
            .setTitle("Approve Request?")
            .setMessage("Move this request to Pending Payment?")
            .setPositiveButton("Approve", (dialog, which) -> updateBookingStatus(booking, "APPROVED", "Request Approved", null))
            .setNegativeButton("Cancel", null)
            .show();
    }

    @Override public void onDeclineClick(Booking booking) {
        new MaterialAlertDialogBuilder(requireContext())
            .setTitle("Reject Request?")
            .setMessage("Are you sure?")
            .setPositiveButton("Reject", (dialog, which) -> updateBookingStatus(booking, "REJECTED", "Request Rejected", null))
            .setNegativeButton("Cancel", null)
            .show();
    }

    @Override public void onVerifyPaymentClick(Booking booking) {
        new MaterialAlertDialogBuilder(requireContext())
            .setTitle("Verify Payment?")
            .setMessage("Confirm received?")
            .setPositiveButton("Verify", (dialog, which) -> {
                db.collection(FirestoreContract.COLLECTION_BOOKINGS).document(booking.id).get()
                    .addOnSuccessListener(doc -> {
                        Booking fullBooking = doc.toObject(Booking.class);
                        if (fullBooking != null) {
                            fullBooking.id = doc.getId();
                            updateBookingStatus(fullBooking, "CONFIRMED", "Payment Verified", null);
                        } else {
                            updateBookingStatus(booking, "CONFIRMED", "Payment Verified", null);
                        }
                    })
                    .addOnFailureListener(e -> updateBookingStatus(booking, "CONFIRMED", "Payment Verified", null));
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    @Override public void onRejectPaymentClick(Booking booking) {
        new MaterialAlertDialogBuilder(requireContext())
            .setTitle("Reject Payment?")
            .setMessage("Mark invalid?")
            .setPositiveButton("Reject", (dialog, which) -> updateBookingStatus(booking, "APPROVED", "Payment Rejected", null))
            .setNegativeButton("Cancel", null)
            .show();
    }

    @Override public void onCheckInClick(Booking booking) {
        new MaterialAlertDialogBuilder(requireContext())
            .setTitle("Confirm Check-In?")
            .setMessage("Has guest arrived?")
            .setPositiveButton("Confirm", (dialog, which) -> updateBookingStatus(booking, "CHECKED_IN", "Guest Checked In", null))
            .setNegativeButton("Cancel", null)
            .show();
    }

    @Override public void onCheckOutClick(Booking booking) {
        new MaterialAlertDialogBuilder(requireContext())
            .setTitle("Complete Stay?")
            .setMessage("Has guest checked out?")
            .setPositiveButton("Complete", (dialog, which) -> updateBookingStatus(booking, "COMPLETED", "Booking Completed", null))
            .setNegativeButton("Cancel", null)
            .show();
    }

    @Override public void onCancelBookingClick(Booking booking) {
        new MaterialAlertDialogBuilder(requireContext())
            .setTitle("Cancel Booking?")
            .setMessage("Action cannot be undone.")
            .setPositiveButton("Cancel Booking", (dialog, which) -> updateBookingStatus(booking, "CANCELLED", "Booking Cancelled", null))
            .setNegativeButton("Keep Reservation", null)
            .show();
    }

    private void updateBookingStatus(Booking booking, String newStatus, String toastMessage, Map<String, Object> extraUpdates) {
        Map<String, Object> updates = new HashMap<>();
        updates.put(FirestoreContract.FIELD_STATUS, newStatus);
        updates.put(FirestoreContract.FIELD_UPDATED_AT, com.google.firebase.Timestamp.now());
        
        if (extraUpdates != null) updates.putAll(extraUpdates);

        String[] collections = {
            FirestoreContract.COLLECTION_BOOKINGS,
            FirestoreContract.COLLECTION_BOOKINGS_APPROVAL,
            FirestoreContract.COLLECTION_BOOKINGS_TO_PAY,
            FirestoreContract.COLLECTION_BOOKINGS_BOOKED,
            FirestoreContract.COLLECTION_BOOKINGS_HISTORY
        };

        WriteBatch batch = db.batch();
        for (String coll : collections) {
            batch.set(db.collection(coll).document(booking.id), updates, SetOptions.merge());
        }

        if (FirestoreContract.STATUS_BOOKING_CONFIRMED.equals(newStatus)) {
            String monthKey = new SimpleDateFormat("yyyy_MM", Locale.getDefault()).format(new Date());
            String perfDocId = ownerId + "_" + monthKey;
            
            double amountToStore = booking.getResolvedAmount();
            int occupantsToStore = booking.occupants > 0 ? booking.occupants : 1;

            Map<String, Object> perfUpdates = new HashMap<>();
            perfUpdates.put("grossRevenue", FieldValue.increment(amountToStore));
            perfUpdates.put("customerVolume", FieldValue.increment(occupantsToStore));
            perfUpdates.put("updatedAt", com.google.firebase.Timestamp.now());
            perfUpdates.put("ownerId", ownerId);
            perfUpdates.put("month", monthKey);

            batch.set(db.collection("business_performance").document(perfDocId), perfUpdates, SetOptions.merge());
        }

        batch.commit().addOnSuccessListener(aVoid -> {
            if (isAdded()) {
                showSuccessDialog(toastMessage, "The booking status has been updated successfully.");
                if ("APPROVED".equals(newStatus)) chipGroupFilter.check(R.id.chipPendingPayment);
                else if ("CONFIRMED".equals(newStatus) || "CHECKED_IN".equals(newStatus)) chipGroupFilter.check(R.id.chipConfirmed);
                else if ("REJECTED".equals(newStatus) || "CANCELLED".equals(newStatus)) chipGroupFilter.check(R.id.chipCancelled);
                else if ("COMPLETED".equals(newStatus)) chipGroupFilter.check(R.id.chipCompleted);
            }
        }).addOnFailureListener(e -> {
            if (isAdded()) Toast.makeText(getContext(), "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (globalListener != null) globalListener.remove();
        if (listListener != null) listListener.remove();
    }
}
