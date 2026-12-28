package gr.care4all.app.ui.search;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import java.util.Collections;

import gr.care4all.app.databinding.ItemSectionTitleBinding;

/**
 * Ο τίτλος μιας ενότητας ως λίστα με μία γραμμή ή, αν η ενότητα είναι κενή, με καμία. Έτσι ο
 * ConcatAdapter τον βάζει πάνω από τις δικές της γραμμές και κυλά μαζί τους.
 */
class SectionTitleAdapter extends ListAdapter<String, SectionTitleAdapter.TitleViewHolder> {

    private final int title;
    private final Runnable onMoreClick;

    /** @param onMoreClick τι κάνει το κουμπί ή null για ενότητα που δεν έχει ποτέ κουμπί */
    SectionTitleAdapter(@StringRes int title, @Nullable Runnable onMoreClick) {
        super(DIFFERENCES);
        this.title = title;
        this.onMoreClick = onMoreClick;
    }

    /** @param moreText το κείμενο του κουμπιού ή κενό αν φαίνονται ήδη όλα */
    void show(String moreText) {
        submitList(Collections.singletonList(moreText));
    }

    void hide() {
        submitList(Collections.emptyList());
    }

    @NonNull
    @Override
    public TitleViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        return new TitleViewHolder(ItemSectionTitleBinding.inflate(inflater, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull TitleViewHolder holder, int position) {
        String moreText = getItem(position);
        holder.binding.titleText.setText(title);
        holder.binding.moreButton.setText(moreText);
        holder.binding.moreButton.setVisibility(moreText.isEmpty() ? View.GONE : View.VISIBLE);
        holder.binding.moreButton.setOnClickListener(view -> onMoreClick.run());
    }

    static class TitleViewHolder extends RecyclerView.ViewHolder {

        final ItemSectionTitleBinding binding;

        TitleViewHolder(ItemSectionTitleBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }

    private static final DiffUtil.ItemCallback<String> DIFFERENCES =
            new DiffUtil.ItemCallback<String>() {
                @Override
                public boolean areItemsTheSame(@NonNull String oldItem, @NonNull String newItem) {
                    return true; // Υπάρχει μόνο μία γραμμή. Αλλάζει το κείμενο του κουμπιού της.
                }

                @Override
                public boolean areContentsTheSame(@NonNull String oldItem,
                                                  @NonNull String newItem) {
                    return oldItem.equals(newItem);
                }
            };
}
