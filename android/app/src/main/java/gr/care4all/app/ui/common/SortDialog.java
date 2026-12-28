package gr.care4all.app.ui.common;

import android.content.Context;

import androidx.annotation.StringRes;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.function.IntConsumer;

import gr.care4all.app.R;

/** Το παράθυρο «Ταξινόμηση» στα αποτελέσματα και στον κατάλογο καταστημάτων. */
public final class SortDialog {

    private SortDialog() {
    }

    /**
     * @param current  η θέση της τωρινής επιλογής μέσα στο labels
     * @param onChoice παίρνει τη θέση που πάτησε ο χρήστης. Το παράθυρο κλείνει μόνο του
     */
    public static void show(Context context, @StringRes int[] labels, int current,
                            IntConsumer onChoice) {
        String[] texts = new String[labels.length];
        for (int i = 0; i < labels.length; i++) {
            texts[i] = context.getString(labels[i]);
        }
        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.results_sort)
                .setSingleChoiceItems(texts, current, (dialog, which) -> {
                    onChoice.accept(which);
                    dialog.dismiss();
                })
                .show();
    }
}
