package impastay.com.ui.listings;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import impastay.com.R;
import impastay.com.core.models.RentalUnit;
import java.util.List;

public class ListingsAdapter extends RecyclerView.Adapter<ListingsAdapter.ViewHolder> {

    private List<RentalUnit> units;
    private OnListingClickListener listener;

    public interface OnListingClickListener {
        void onListingClick(RentalUnit unit);
        void onListingLongClick(RentalUnit unit);
    }

    public ListingsAdapter(List<RentalUnit> units, OnListingClickListener listener) {
        this.units = units;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_listing_full, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        RentalUnit unit = units.get(position);
        holder.tvTitle.setText(unit.title);
        holder.tvAddress.setText(unit.address);
        
        // Hide base price from initial display of cards
        holder.tvPrice.setVisibility(View.GONE);

        if (unit.images != null && !unit.images.isEmpty()) {
            Glide.with(holder.itemView.getContext())
                .load(unit.images.get(0))
                .placeholder(android.R.drawable.ic_menu_gallery)
                .into(holder.ivImage);
        }

        holder.itemView.setOnClickListener(v -> listener.onListingClick(unit));
        holder.itemView.setOnLongClickListener(v -> {
            listener.onListingLongClick(unit);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return units.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView ivImage;
        TextView tvTitle, tvAddress, tvPrice;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivImage = itemView.findViewById(R.id.ivListingImage);
            tvTitle = itemView.findViewById(R.id.tvListingTitle);
            tvAddress = itemView.findViewById(R.id.tvListingAddress);
            tvPrice = itemView.findViewById(R.id.tvListingPrice);
        }
    }
}
