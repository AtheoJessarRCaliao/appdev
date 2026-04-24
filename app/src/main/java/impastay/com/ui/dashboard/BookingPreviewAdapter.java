package impastay.com.ui.dashboard;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.google.firebase.firestore.FirebaseFirestore;
import impastay.com.R;
import impastay.com.core.constants.FirestoreContract;
import impastay.com.core.models.Booking;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

public class BookingPreviewAdapter extends RecyclerView.Adapter<BookingPreviewAdapter.ViewHolder> {

    private List<Booking> bookings;
    private SimpleDateFormat dateFormat = new SimpleDateFormat("MMM dd", Locale.getDefault());
    private NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(new Locale("en", "PH"));
    private FirebaseFirestore db = FirebaseFirestore.getInstance();

    public BookingPreviewAdapter(List<Booking> bookings) {
        this.bookings = bookings;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_booking_preview, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Booking booking = bookings.get(position);
        
        // Resolve Guest Name
        String resolvedName = booking.getResolvedGuestName();
        if ("Guest User".equals(resolvedName) && booking.tenantId != null) {
            db.collection(FirestoreContract.COLLECTION_USERS).document(booking.tenantId)
                .get().addOnSuccessListener(doc -> {
                    if (doc.exists()) holder.tvTenant.setText(doc.getString("name"));
                });
        }
        holder.tvTenant.setText(resolvedName);
        
        // Resolve Dates
        if (booking.getResolvedStartDate() != null && booking.getResolvedEndDate() != null) {
            String dateRange = dateFormat.format(booking.getResolvedStartDate()) + " - " + dateFormat.format(booking.getResolvedEndDate());
            holder.tvDates.setText(dateRange);
        } else {
            holder.tvDates.setText("Dates pending");
        }

        // Show Status and Amount
        holder.tvStatus.setText(booking.status != null ? booking.status : "PENDING");
        
        // Optionally show amount in preview if your layout supports it
        // holder.tvAmount.setText(currencyFormat.format(booking.getResolvedAmount()));
    }

    @Override
    public int getItemCount() {
        return bookings.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvTenant, tvDates, tvStatus;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTenant = itemView.findViewById(R.id.tvBookingTenant);
            tvDates = itemView.findViewById(R.id.tvBookingDates);
            tvStatus = itemView.findViewById(R.id.tvBookingStatus);
        }
    }
}
