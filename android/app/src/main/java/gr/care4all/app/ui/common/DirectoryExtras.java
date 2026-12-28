package gr.care4all.app.ui.common;

import android.content.Intent;

import androidx.annotation.Nullable;
import androidx.core.content.IntentCompat;

import gr.care4all.app.data.model.ServiceCategory;
import gr.care4all.app.search.SearchOrigin;

/**
 * Η λίστα και ο χάρτης όλων των καταστημάτων είναι δύο όψεις των ίδιων στοιχείων. Εδώ βρίσκονται
 * όσα στέλνει η μία στην άλλη, ώστε η εναλλαγή να κρατά το σημείο και την κατηγορία.
 */
public final class DirectoryExtras {

    private static final String SWITCHED = "gr.care4all.app.extra.SWITCHED";

    private DirectoryExtras() {
    }

    /** @param category η επιλεγμένη κατηγορία ή null για όλες */
    public static Intent put(Intent intent, SearchOrigin origin,
                             @Nullable ServiceCategory category) {
        return intent.putExtra(SearchExtras.ORIGIN, origin)
                .putExtra(SearchExtras.CATEGORY, category);
    }

    @Nullable
    public static ServiceCategory readCategory(Intent intent) {
        return IntentCompat.getSerializableExtra(
                intent, SearchExtras.CATEGORY, ServiceCategory.class);
    }

    /** Σημειώνει ότι η μία όψη ανοίγει πάνω από την άλλη. */
    public static Intent markSwitched(Intent intent) {
        return intent.putExtra(SWITCHED, true);
    }

    /** true όταν η άλλη όψη βρίσκεται ακριβώς από κάτω, άρα η επιστροφή σε αυτήν είναι finish(). */
    public static boolean isSwitched(Intent intent) {
        return intent.getBooleanExtra(SWITCHED, false);
    }
}
