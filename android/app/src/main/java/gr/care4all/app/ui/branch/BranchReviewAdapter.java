package gr.care4all.app.ui.branch;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import gr.care4all.app.R;
import gr.care4all.app.data.model.BranchReview;
import gr.care4all.app.databinding.ItemBranchReviewBinding;
import gr.care4all.app.review.ReviewRules;
import gr.care4all.app.ui.common.Formatters;

/** Οι αξιολογήσεις ενός καταστήματος, από την πιο πρόσφατη. */
class BranchReviewAdapter
        extends ListAdapter<BranchReview, BranchReviewAdapter.ReviewViewHolder> {

    BranchReviewAdapter() {
        super(DIFFERENCES);
    }

    @NonNull
    @Override
    public ReviewViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        return new ReviewViewHolder(ItemBranchReviewBinding.inflate(inflater, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ReviewViewHolder holder, int position) {
        BranchReview review = getItem(position);
        ItemBranchReviewBinding binding = holder.binding;
        binding.reviewDivider.setVisibility(position == 0 ? View.GONE : View.VISIBLE);
        binding.authorText.setText(review.getAuthor());
        binding.dateText.setText(
                Formatters.dateWithYear(review.getCreatedAt().toLocalDate()));
        binding.ratingBar.setRating(review.getRating());
        binding.ratingBar.setContentDescription(binding.getRoot().getContext().getString(
                R.string.branch_review_stars, review.getRating(), ReviewRules.MAX_RATING));
        binding.commentText.setText(review.getComment());
        binding.commentText.setVisibility(
                review.getComment().isEmpty() ? View.GONE : View.VISIBLE);
    }

    static class ReviewViewHolder extends RecyclerView.ViewHolder {

        final ItemBranchReviewBinding binding;

        ReviewViewHolder(ItemBranchReviewBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }

    /** Μια αξιολόγηση δεν αλλάζει μετά την υποβολή, άρα αρκεί να ξεχωρίζει ποια είναι. */
    private static final DiffUtil.ItemCallback<BranchReview> DIFFERENCES =
            new DiffUtil.ItemCallback<BranchReview>() {
                @Override
                public boolean areItemsTheSame(@NonNull BranchReview oldItem,
                                               @NonNull BranchReview newItem) {
                    return oldItem.getCreatedAt().equals(newItem.getCreatedAt())
                            && oldItem.getAuthor().equals(newItem.getAuthor());
                }

                @Override
                public boolean areContentsTheSame(@NonNull BranchReview oldItem,
                                                  @NonNull BranchReview newItem) {
                    return true;
                }
            };
}
