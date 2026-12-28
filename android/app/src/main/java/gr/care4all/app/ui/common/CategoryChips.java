package gr.care4all.app.ui.common;

import android.view.LayoutInflater;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.google.android.material.chip.Chip;

import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

import gr.care4all.app.R;
import gr.care4all.app.data.model.ServiceCategory;
import gr.care4all.app.databinding.ItemServiceCategoryBinding;
import gr.care4all.app.databinding.ViewCategoryChipsBinding;

/**
 * Η σειρά με τις κατηγορίες (view_category_chips) στις υπηρεσίες, στον κατάλογο καταστημάτων και
 * στον χάρτη. Ποια είναι επιλεγμένη το θυμάται το ViewModel κάθε οθόνης. Εδώ μόνο εμφανίζεται.
 */
public class CategoryChips {

    private final ViewCategoryChipsBinding binding;
    private final Consumer<ServiceCategory> onClick;
    private List<ServiceCategory> shown = Collections.emptyList();

    /** @param onClick παίρνει την κατηγορία που πατήθηκε ή null για το «Όλα» */
    public CategoryChips(ViewCategoryChipsBinding binding, Consumer<ServiceCategory> onClick) {
        this.binding = binding;
        this.onClick = onClick;
    }

    /** Για υπηρεσίες: μόνο οι κατηγορίες. */
    public void showForServices(List<ServiceCategory> categories) {
        binding.categoryChips.removeAllViews();
        for (ServiceCategory category : categories) {
            add(category, CategoryInfo.of(category).name);
        }
    }

    /** Για καταστήματα: πρώτα το «Όλα» και μετά όσες κατηγορίες έχουν κατάστημα. */
    public void showForBranches(List<ServiceCategory> categories) {
        if (categories.equals(shown)) {
            return; // Αλλιώς κάθε πάτημα θα τα ξανάφτιαχνε και η σειρά θα γύριζε στην αρχή.
        }
        shown = categories;
        binding.categoryChips.removeAllViews();
        add(null, R.string.branches_all_categories);
        for (ServiceCategory category : categories) {
            add(category, CategoryInfo.of(category).name);
        }
    }

    /** Κάθε Chip θυμάται στο tag του ποια κατηγορία δείχνει. */
    private void add(@Nullable ServiceCategory category, @StringRes int text) {
        LayoutInflater inflater = LayoutInflater.from(binding.getRoot().getContext());
        Chip chip = ItemServiceCategoryBinding.inflate(
                inflater, binding.categoryChips, false).getRoot();
        chip.setText(text);
        chip.setTag(category);
        chip.setOnClickListener(view -> onClick.accept(category));
        binding.categoryChips.addView(chip);
    }

    /** @param category η επιλεγμένη ή null για το «Όλα» */
    public void check(@Nullable ServiceCategory category) {
        for (int i = 0; i < binding.categoryChips.getChildCount(); i++) {
            Chip chip = (Chip) binding.categoryChips.getChildAt(i);
            chip.setChecked(chip.getTag() == category);
            if (chip.isChecked()) {
                scrollTo(chip);
            }
        }
    }

    /** Όταν ο χρήστης ψάχνει με κείμενο, τα αποτελέσματα είναι από όλες τις κατηγορίες. */
    public void clearCheck() {
        for (int i = 0; i < binding.categoryChips.getChildCount(); i++) {
            ((Chip) binding.categoryChips.getChildAt(i)).setChecked(false);
        }
    }

    /** Η επιλεγμένη κατηγορία μπορεί να είναι έξω από την οθόνη. */
    private void scrollTo(View chip) {
        // Με το post περιμένουμε να πάρουν τα Chip τη θέση τους.
        binding.getRoot().post(() -> binding.getRoot().smoothScrollTo(
                chip.getLeft() - (binding.getRoot().getWidth() - chip.getWidth()) / 2, 0));
    }
}
