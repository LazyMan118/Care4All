package gr.care4all.app.ui.results;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import java.util.Collections;
import java.util.List;

import gr.care4all.app.data.model.Branch;
import gr.care4all.app.databinding.ItemResultBinding;
import gr.care4all.app.search.SearchResult;
import gr.care4all.app.ui.common.FavoriteViews;

/** Οι κάρτες των διαθέσιμων καταστημάτων. */
public class ResultAdapter extends ListAdapter<SearchResult, ResultAdapter.ResultViewHolder> {

    public interface OnResultClickListener {
        void onResultClick(SearchResult result);

        void onFavoriteClick(Branch branch, boolean favorite);
    }

    private final OnResultClickListener listener;
    private List<Integer> favoriteIds = Collections.emptyList();

    public ResultAdapter(OnResultClickListener listener) {
        super(DIFFERENCES);
        this.listener = listener;
    }

    /** Τα αγαπημένα αλλάζουν ανεξάρτητα από την αναζήτηση, άρα δεν τα βλέπει το DIFFERENCES. */
    public void setFavoriteIds(List<Integer> newFavoriteIds) {
        favoriteIds = newFavoriteIds;
        // Το δεύτερο όρισμα λέει ότι άλλαξε μόνο ένα μέρος, οπότε η κάρτα δεν αναβοσβήνει.
        notifyItemRangeChanged(0, getItemCount(), "favorite");
    }

    @NonNull
    @Override
    public ResultViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        return new ResultViewHolder(ItemResultBinding.inflate(inflater, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ResultViewHolder holder, int position) {
        SearchResult result = getItem(position);
        Branch branch = result.getBranch();
        ItemResultBinding binding = holder.binding;
        ResultCard.show(binding, branch, result.getDistanceMeters(), result);
        binding.getRoot().setOnClickListener(view -> listener.onResultClick(result));

        boolean favorite = favoriteIds.contains(branch.getId());
        FavoriteViews.show(binding.header.favoriteButton, favorite, branch.getName());
        binding.header.favoriteButton.setOnClickListener(view -> {
            FavoriteViews.animatePress(view);
            listener.onFavoriteClick(branch, !favorite);
        });
    }

    static class ResultViewHolder extends RecyclerView.ViewHolder {

        final ItemResultBinding binding;

        ResultViewHolder(ItemResultBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }

    private static final DiffUtil.ItemCallback<SearchResult> DIFFERENCES =
            new DiffUtil.ItemCallback<SearchResult>() {
                @Override
                public boolean areItemsTheSame(@NonNull SearchResult oldItem,
                                               @NonNull SearchResult newItem) {
                    return oldItem.getBranch().getId() == newItem.getBranch().getId();
                }

                @Override
                public boolean areContentsTheSame(@NonNull SearchResult oldItem,
                                                  @NonNull SearchResult newItem) {
                    return oldItem.getTotalPriceCents() == newItem.getTotalPriceCents()
                            && oldItem.getDistanceMeters() == newItem.getDistanceMeters()
                            && oldItem.getTotalDurationMinutes() == newItem.getTotalDurationMinutes()
                            && oldItem.getStartTime().equals(newItem.getStartTime());
                }
            };
}
