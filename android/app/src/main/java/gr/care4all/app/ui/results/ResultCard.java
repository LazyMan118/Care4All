package gr.care4all.app.ui.results;

import android.content.Context;
import android.view.View;

import androidx.annotation.Nullable;

import gr.care4all.app.R;
import gr.care4all.app.data.model.Branch;
import gr.care4all.app.databinding.ItemResultBinding;
import gr.care4all.app.search.SearchResult;
import gr.care4all.app.ui.common.BranchHeader;
import gr.care4all.app.ui.common.Formatters;

/** Γεμίζει την κάρτα item_result.xml. Η ίδια κάρτα υπάρχει στη λίστα (C06) και στον χάρτη (C07). */
public final class ResultCard {

    private ResultCard() {
    }

    /** @param result τιμή και ώρα, ή null για κατάστημα που δεν προέρχεται από αναζήτηση */
    public static void show(ItemResultBinding binding, Branch branch, int distanceMeters,
                            @Nullable SearchResult result) {
        Context context = binding.getRoot().getContext();
        if (result == null) {
            BranchHeader.showWithAddress(binding.header, branch, distanceMeters);
        } else {
            BranchHeader.showWithArea(binding.header, branch, distanceMeters);
        }

        binding.visitDetails.setVisibility(result == null ? View.GONE : View.VISIBLE);
        // Σε χαμηλή οθόνη η γραμμή θα έπαιρνε ύψος από τον χάρτη. Η κάρτα πατιέται και χωρίς αυτήν.
        boolean showOpenText = result == null
                && context.getResources().getBoolean(R.bool.tall_screen);
        binding.openText.setVisibility(showOpenText ? View.VISIBLE : View.GONE);
        if (result != null) {
            binding.priceText.setText(Formatters.money(result.getTotalPriceCents()));
            binding.timeText.setText(
                    Formatters.timeRange(result.getStartTime(), result.getEndTime()));
            binding.durationText.setText(context.getString(R.string.result_duration,
                    Formatters.minutes(context, result.getTotalDurationMinutes())));
        }
    }
}
