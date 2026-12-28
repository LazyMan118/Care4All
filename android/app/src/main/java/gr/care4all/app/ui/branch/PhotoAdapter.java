package gr.care4all.app.ui.branch;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import gr.care4all.app.R;
import gr.care4all.app.databinding.ItemBranchPhotoBinding;
import gr.care4all.app.ui.common.Photos;

/** Οι φωτογραφίες της συλλογής. Το ViewPager2 είναι RecyclerView με μία εικόνα ανά σελίδα. */
class PhotoAdapter extends RecyclerView.Adapter<PhotoAdapter.PhotoViewHolder> {

    private final List<String> photos;
    private final String branchName;

    PhotoAdapter(List<String> photos, String branchName) {
        this.photos = photos;
        this.branchName = branchName;
    }

    @Override
    public int getItemCount() {
        return photos.size();
    }

    @NonNull
    @Override
    public PhotoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        return new PhotoViewHolder(ItemBranchPhotoBinding.inflate(inflater, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull PhotoViewHolder holder, int position) {
        Photos.showLarge(holder.binding.getRoot(), photos.get(position));
        holder.binding.getRoot().setContentDescription(holder.itemView.getContext().getString(
                R.string.branch_photo_description, position + 1, photos.size(), branchName));
    }

    static class PhotoViewHolder extends RecyclerView.ViewHolder {

        final ItemBranchPhotoBinding binding;

        PhotoViewHolder(ItemBranchPhotoBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
