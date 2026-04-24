package impastay.com.ui.bookings;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.firebase.firestore.FirebaseFirestore;
import impastay.com.R;
import impastay.com.core.constants.FirestoreContract;
import impastay.com.core.models.Booking;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class BookingsAdapter extends RecyclerView.Adapter<BookingsAdapter.ViewHolder> {

    private List<Booking> bookings;
    private OnBookingClickListener listener;
    private SimpleDateFormat dateFormat = new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault());
    private NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(new Locale("en", "PH"));
    private FirebaseFirestore db = FirebaseFirestore.getInstance();

    public interface OnBookingClickListener {
        void onBookingClick(Booking booking);
        void onBookingLongClick(Booking booking);
        void onAcceptClick(Booking booking);
        void onQuickConfirmClick(Booking booking);
        void onDeclineClick(Booking booking);
        void onVerifyPaymentClick(Booking booking);
        void onRejectPaymentClick(Booking booking);
        void onCheckInClick(Booking booking);
        void onCheckOutClick(Booking booking);
        void onCancelBookingClick(Booking booking);
        void onDownloadInvoiceClick(Booking booking);
    }

    public BookingsAdapter(List<Booking> bookings, OnBookingClickListener listener) {
        this.bookings = bookings;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_booking_full, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Booking booking = bookings.get(position);
        final int currentPos = holder.getAdapterPosition();
        
        String resolvedName = booking.getResolvedGuestName();
        holder.tvTenant.setText(resolvedName);
        if ("Guest User".equals(resolvedName) && booking.tenantId != null) {
            db.collection(FirestoreContract.COLLECTION_USERS).document(booking.tenantId)
                .get().addOnSuccessListener(doc -> {
                    if (doc.exists() && holder.getAdapterPosition() == currentPos) {
                        String name = doc.getString("name");
                        if (name != null) holder.tvTenant.setText(name);
                    }
                });
        }

        if ((booking.unitTitle == null || booking.unitTitle.isEmpty()) && booking.unitId != null) {
            holder.tvUnit.setText("Loading property...");
            db.collection(FirestoreContract.COLLECTION_UNITS).document(booking.unitId)
                .get().addOnSuccessListener(doc -> {
                    if (doc.exists() && holder.getAdapterPosition() == currentPos) {
                        holder.tvUnit.setText(doc.getString("title"));
                    }
                });
        } else {
            holder.tvUnit.setText(booking.unitTitle != null && !booking.unitTitle.isEmpty() ? booking.unitTitle : "Property Unit");
        }

        double amount = booking.getResolvedAmount();
        holder.tvPrice.setText(currencyFormat.format(amount));
        if (amount <= 0 && booking.id != null) {
            db.collection(FirestoreContract.COLLECTION_INVOICES).document(booking.id)
                .get().addOnSuccessListener(doc -> {
                    if (doc.exists() && holder.getAdapterPosition() == currentPos) {
                        Double invAmount = doc.getDouble("amount");
                        if (invAmount != null && invAmount > 0) {
                            holder.tvPrice.setText(currencyFormat.format(invAmount));
                        }
                    }
                });
        }

        String status = booking.status != null ? booking.status.toUpperCase() : "PENDING";
        holder.tvStatus.setText(status.replace("_", " "));
        updateStatusStyle(holder.tvStatus, status);
        
        // Date Issued
        Date issued = booking.createdAt;
        if (issued != null) {
            holder.tvDateIssued.setText("Issued: " + dateFormat.format(issued));
            holder.tvDateIssued.setVisibility(View.VISIBLE);
        } else {
            holder.tvDateIssued.setVisibility(View.GONE);
        }

        Date start = booking.getResolvedStartDate();
        Date end = booking.getResolvedEndDate();
        if (start != null) {
            holder.tvCheckIn.setText(dateFormat.format(start));
        } else {
            holder.tvCheckIn.setText("N/A");
        }
        if (end != null) {
            holder.tvCheckOut.setText(dateFormat.format(end));
        } else {
            holder.tvCheckOut.setText("N/A");
        }

        resetActionVisibility(holder);

        switch (status) {
            case "PENDING":
            case "REQUESTED":
                holder.tvActionGuidance.setVisibility(View.VISIBLE);
                holder.tvActionGuidance.setText("Next step: Review request and Approve to allow guest payment.");
                holder.layoutPendingActions.setVisibility(View.VISIBLE);
                holder.btnConfirm.setVisibility(View.VISIBLE);
                break;
            case "APPROVED":
                holder.tvActionGuidance.setVisibility(View.VISIBLE);
                holder.tvActionGuidance.setText("Next step: Waiting for guest to upload proof of payment. Verify when received.");
                holder.layoutPaymentActions.setVisibility(View.VISIBLE);
                break;
            case "CONFIRMED":
                holder.tvActionGuidance.setVisibility(View.VISIBLE);
                holder.tvActionGuidance.setText("Next step: Guest is confirmed. Mark as Checked-In upon arrival.");
                holder.btnCheckIn.setVisibility(View.VISIBLE);
                holder.btnCancelBooking.setVisibility(View.VISIBLE);
                break;
            case "CHECKED_IN":
                holder.tvActionGuidance.setVisibility(View.VISIBLE);
                holder.tvActionGuidance.setText("Next step: Guest is staying. Complete stay upon check-out.");
                holder.btnCheckOut.setVisibility(View.VISIBLE);
                break;
            case "COMPLETED":
                holder.tvActionGuidance.setVisibility(View.VISIBLE);
                holder.tvActionGuidance.setText("Stay completed and checked out.");
                break;
            case "CANCELLED":
            case "REJECTED":
                holder.tvActionGuidance.setVisibility(View.VISIBLE);
                holder.tvActionGuidance.setText("This reservation has been cancelled or rejected.");
                break;
        }

        holder.itemView.setOnClickListener(v -> listener.onBookingClick(booking));
        holder.itemView.setOnLongClickListener(v -> {
            listener.onBookingLongClick(booking);
            return true;
        });
        
        holder.btnAccept.setOnClickListener(v -> listener.onAcceptClick(booking));
        holder.btnConfirm.setOnClickListener(v -> listener.onQuickConfirmClick(booking));
        holder.btnDecline.setOnClickListener(v -> listener.onDeclineClick(booking));
        holder.btnVerifyPayment.setOnClickListener(v -> listener.onVerifyPaymentClick(booking));
        holder.btnRejectPayment.setOnClickListener(v -> listener.onRejectPaymentClick(booking));
        holder.btnCheckIn.setOnClickListener(v -> listener.onCheckInClick(booking));
        holder.btnCheckOut.setOnClickListener(v -> listener.onCheckOutClick(booking));
        holder.btnCancelBooking.setOnClickListener(v -> listener.onCancelBookingClick(booking));
        holder.btnDownloadInvoice.setOnClickListener(v -> listener.onDownloadInvoiceClick(booking));
    }

    private void resetActionVisibility(ViewHolder holder) {
        holder.tvActionGuidance.setVisibility(View.GONE);
        holder.layoutPendingActions.setVisibility(View.GONE);
        holder.btnConfirm.setVisibility(View.GONE);
        holder.btnCheckIn.setVisibility(View.GONE);
        holder.btnCheckOut.setVisibility(View.GONE);
        holder.layoutPaymentActions.setVisibility(View.GONE);
        holder.btnCancelBooking.setVisibility(View.GONE);
    }

    private void updateStatusStyle(Chip chip, String status) {
        int colorRes = R.color.primaryColor;
        int textColorRes = R.color.white;
        
        switch (status) {
            case "PENDING":
            case "REQUESTED": 
                colorRes = R.color.accentColor; 
                textColorRes = R.color.primaryColor; // Dark text on light background
                break;
            case "APPROVED": 
                colorRes = R.color.secondaryColor; 
                textColorRes = R.color.white;
                break;
            case "CONFIRMED": 
                colorRes = R.color.primaryColor; 
                textColorRes = R.color.white;
                break;
            case "CHECKED_IN": 
                colorRes = R.color.secondaryColor; 
                textColorRes = R.color.white;
                break;
            case "COMPLETED": 
            case "CHECKED_OUT": 
                colorRes = R.color.textColor; 
                textColorRes = R.color.white;
                break;
            case "REJECTED":
            case "CANCELLED": 
                colorRes = android.R.color.holo_red_dark; 
                textColorRes = R.color.white;
                break;
        }
        chip.setChipBackgroundColorResource(colorRes);
        chip.setTextColor(chip.getContext().getColor(textColorRes));
    }

    @Override
    public int getItemCount() { return bookings.size(); }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvTenant, tvUnit, tvCheckIn, tvCheckOut, tvDateIssued, tvPrice, tvActionGuidance;
        Chip tvStatus;
        View layoutPendingActions, layoutPaymentActions;
        MaterialButton btnAccept, btnConfirm, btnDecline, btnCheckIn, btnCheckOut, btnVerifyPayment, btnRejectPayment, btnCancelBooking, btnDownloadInvoice;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTenant = itemView.findViewById(R.id.tvBookingTenant);
            tvUnit = itemView.findViewById(R.id.tvBookingUnit);
            tvCheckIn = itemView.findViewById(R.id.tvBookingCheckIn);
            tvCheckOut = itemView.findViewById(R.id.tvBookingCheckOut);
            tvDateIssued = itemView.findViewById(R.id.tvBookingDateIssued);
            tvPrice = itemView.findViewById(R.id.tvBookingPrice);
            tvStatus = itemView.findViewById(R.id.tvBookingStatus);
            tvActionGuidance = itemView.findViewById(R.id.tvActionGuidance);
            layoutPendingActions = itemView.findViewById(R.id.layoutBookingActions);
            layoutPaymentActions = itemView.findViewById(R.id.layoutPaymentActions);
            
            btnAccept = itemView.findViewById(R.id.btnAcceptBooking);
            btnConfirm = itemView.findViewById(R.id.btnConfirm);
            btnDecline = itemView.findViewById(R.id.btnDeclineBooking);
            btnCheckIn = itemView.findViewById(R.id.btnCheckIn);
            btnCheckOut = itemView.findViewById(R.id.btnCheckOut);
            btnVerifyPayment = itemView.findViewById(R.id.btnVerifyPayment);
            btnRejectPayment = itemView.findViewById(R.id.btnRejectPayment);
            btnCancelBooking = itemView.findViewById(R.id.btnCancelBooking);
            btnDownloadInvoice = itemView.findViewById(R.id.btnDownloadCardInvoice);
        }
    }
}
