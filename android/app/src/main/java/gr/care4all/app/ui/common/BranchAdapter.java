package gr.care4all.app.ui.common;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import java.util.Collections;
import java.util.List;

import gr.care4all.app.data.model.Branch;
import gr.care4all.app.databinding.ItemBranchBinding;
import gr.care4all.app.search.SearchOrigin;

/**
 * Οι κάρτες καταστημάτων στον κατάλογο, στην αναζήτηση και στα αγαπημένα. Δεν γράφουν τιμή ή ώρα,
 * γιατί εκεί ο χρήστης δεν έχει ζητήσει ακόμη υπηρεσίες.
 */
public class BranchAdapter extends ListAdapter<Branch, BranchAdapter.BranchViewHolder> {

    public interface OnBranchClickListener {
        void onBranchClick(Branch branch);

        void onFavoriteClick(Branch branch, boolean favorite);
    }

    private final OnBranchClickListener listener;
    private List<Integer> favoriteIds = Collections.emptyList();
    private SearchOrigin origin = SearchOrigin.DEFAULT;

    public BranchAdapter(OnBranchClickListener listener) {
        super(DIFFERENCES);
        this.listener = listener;
    }

    /**
     * Τα αγαπημένα και το σημείο αλλάζουν χωρίς να αλλάξει η λίστα, άρα δεν τα βλέπει το
     * DIFFERENCES.
     */
    public void setFavoriteIds(List<Integer> newFavoriteIds) {
        favoriteIds = newFavoriteIds;
        // Το δεύτερο όρισμα λέει ότι άλλαξε μόνο ένα μέρος, οπότε η κάρτα δεν αναβοσβήνει.
        notifyItemRangeChanged(0, getItemCount(), "favorite");
    }

    /** Από πού μετρά η απόσταση κάθε καταστήματος. */
    public void setOrigin(SearchOrigin newOrigin) {
        if (!newOrigin.equals(origin)) {
            origin = newOrigin;
            notifyItemRangeChanged(0, getItemCount(), "distance");
        }
    }

    @NonNull
    @Override
    public BranchViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        return new BranchViewHolder(ItemBranchBinding.inflate(inflater, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull BranchViewHolder holder, int position) {
        Branch branch = getItem(position);
        ItemBranchBinding binding = holder.binding;

        int distance = origin.distanceInMetersTo(branch.getLocation());
        BranchHeader.showWithAddress(binding.header, branch, distance);
        binding.getRoot().setOnClickListener(view -> listener.onBranchClick(branch));

        // Η καρδιά είναι ξεχωριστό κουμπί: το πάτημά της δεν ανοίγει το κατάστημα.
        boolean favorite = favoriteIds.contains(branch.getId());
        FavoriteViews.show(binding.header.favoriteButton, favorite, branch.getName());
        binding.header.favoriteButton.setOnClickListener(view -> {
            FavoriteViews.animatePress(view);
            listener.onFavoriteClick(branch, !favorite);
        });
    }

    static class BranchViewHolder extends RecyclerView.ViewHolder {

        final ItemBranchBinding binding;

        BranchViewHolder(ItemBranchBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }

    private static final DiffUtil.ItemCallback<Branch> DIFFERENCES =
            new DiffUtil.ItemCallback<Branch>() {
                @Override
                public boolean areItemsTheSame(@NonNull Branch oldItem, @NonNull Branch newItem) {
                    return oldItem.getId() == newItem.getId();
                }

                @Override
                public boolean areContentsTheSame(@NonNull Branch oldItem,
                                                  @NonNull Branch newItem) {
                    // Ό,τι γράφει η κάρτα. Αν αλλάξει κάτι από αυτά, ξανασχεδιάζεται μόνο εκείνη.
                    return oldItem.getName().equals(newItem.getName())
                            && oldItem.getCategory().equals(newItem.getCategory())
                            && oldItem.getAddress().equals(newItem.getAddress())
                            && oldItem.getCoverPhoto().equals(newItem.getCoverPhoto())
                            && oldItem.getRating().getCount() == newItem.getRating().getCount()
                            && oldItem.getRating().getAverage() == newItem.getRating().getAverage();
                }
            };
}
