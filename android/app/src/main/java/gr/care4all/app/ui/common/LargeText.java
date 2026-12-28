package gr.care4all.app.ui.common;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import com.google.android.material.button.MaterialButtonToggleGroup;

/**
 * Πολύ μεγάλα γράμματα από τις ρυθμίσεις προσβασιμότητας του Android, 150% έως 200%. Εκεί ό,τι
 * στέκεται δίπλα δίπλα χρειάζεται άλλη διάταξη, αλλιώς οι λέξεις κόβονται στη μέση.
 */
public final class LargeText {

    private static final float LIMIT = 1.5f;

    private LargeText() {
    }

    public static boolean isOn(Context context) {
        return context.getResources().getConfiguration().fontScale >= LIMIT;
    }

    /** Βάζει τα κουμπιά μιας ομάδας το ένα κάτω από το άλλο, αν τα γράμματα είναι πολύ μεγάλα. */
    public static void stackIfNeeded(MaterialButtonToggleGroup group) {
        if (!isOn(group.getContext())) {
            return;
        }
        group.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i < group.getChildCount(); i++) {
            View button = group.getChildAt(i);
            button.setLayoutParams(new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
    }
}
