package impastay.com.ui.dashboard;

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

public class ListingPreviewAdapter extends RecyclerView.Adapter<ListingPreviewAdapter.ViewHolder> {

    private List<RentalUnit> units;

    public ListingPreviewAdapter(List<RentalUnit> units) {
        this.units = units;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_listing_preview, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        RentalUnit unit = units.get(position);
        holder.tvTitle.setText(unit.title);
        holder.tvPrice.setText("₱" + unit.basePrice + " / night");
        holder.tvStatus.setText(unit.status);

        // Load image using Glide
        if (unit.images != null && !unit.images.isEmpty()) {
            Glide.with(holder.itemView.getContext())
                .load(unit.images.get(0))
                .placeholder(android.R.drawable.ic_menu_gallery)
                .centerCrop()
                .into(holder.ivUnitImage);
        } else {
            holder.ivUnitImage.setImageResource(android.R.drawable.ic_menu_gallery);
        }
    }

    @Override
    public int getItemCount() {
        return units.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle, tvPrice, tvStatus;
        ImageView ivUnitImage;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvUnitTitle);
            tvPrice = itemView.findViewById(R.id.tvUnitPrice);
            tvStatus = itemView.findViewById(R.id.tvUnitStatus);
            ivUnitImage = itemView.findViewById(R.id.ivUnitImage);
        }
    }
}
