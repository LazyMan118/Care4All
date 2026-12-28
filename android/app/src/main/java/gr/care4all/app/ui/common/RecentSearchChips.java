package gr.care4all.app.ui.common;

import android.view.LayoutInflater;
import android.view.View;

import com.google.android.material.chip.Chip;

import java.util.List;
import java.util.function.Consumer;

import gr.care4all.app.databinding.ItemRecentSearchBinding;
import gr.care4all.app.databinding.ViewRecentSearchesBinding;

/** Γεμίζει την ενότητα «Πρόσφατες αναζητήσεις» (view_recent_searches). */
public final class RecentSearchChips {

    private RecentSearchChips() {
    }

    /** @param texts όσα προτείνουμε ξανά. Αν δεν υπάρχει κανένα, κρύβεται όλη η ενότητα. */
    public static void show(ViewRecentSearchesBinding binding, List<String> texts,
                            Consumer<String> onClick) {
        binding.getRoot().setVisibility(texts.isEmpty() ? View.GONE : View.VISIBLE);
        binding.recentChips.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(binding.getRoot().getContext());
        for (String text : texts) {
            Chip chip = ItemRecentSearchBinding.inflate(
                    inflater, binding.recentChips, false).getRoot();
            chip.setText(text);
            chip.setOnClickListener(view -> onClick.accept(text));
            binding.recentChips.addView(chip);
        }
    }
}
