package gr.care4all.app.ui.common;

import android.content.Intent;

import androidx.core.content.IntentCompat;

import gr.care4all.app.search.SearchCriteria;
import gr.care4all.app.search.SearchOrigin;

/**
 * Τα κλειδιά με τα οποία οι Activities ανταλλάσσουν δεδομένα μέσα σε Intents.
 * Αποστολέας και παραλήπτης πρέπει να χρησιμοποιούν το ίδιο κλειδί, γι' αυτό γράφεται μία φορά εδώ.
 */
public final class SearchExtras {

    public static final String CRITERIA = "gr.care4all.app.extra.CRITERIA";
    public static final String CATEGORY = "gr.care4all.app.extra.CATEGORY";
    public static final String ORIGIN = "gr.care4all.app.extra.ORIGIN";

    private SearchExtras() {
    }

    /**
     * Τα κριτήρια μαζί με όσα άλλαξε η οθόνη που μόλις έκλεισε. Ο κατάλογος και ο χάρτης όλων των
     * καταστημάτων επιστρέφουν μόνο το σημείο, άρα οι υπηρεσίες και η ώρα μένουν όπως ήταν.
     */
    public static SearchCriteria withChangesOf(Intent intent, SearchCriteria criteria) {
        SearchCriteria returned = readCriteria(intent);
        SearchOrigin origin = readOrigin(intent);
        if (returned != null) {
            return returned;
        }
        return origin == null ? criteria : criteria.withOrigin(origin);
    }

    /** Επιστρέφει τα κριτήρια του Intent ή null αν δεν υπάρχουν. */
    public static SearchCriteria readCriteria(Intent intent) {
        if (intent == null) {
            return null;
        }
        return IntentCompat.getSerializableExtra(intent, CRITERIA, SearchCriteria.class);
    }

    /** Επιστρέφει το σημείο που διάλεξε ο χρήστης ή null αν έφυγε χωρίς επιλογή. */
    public static SearchOrigin readOrigin(Intent intent) {
        if (intent == null) {
            return null;
        }
        return IntentCompat.getSerializableExtra(intent, ORIGIN, SearchOrigin.class);
    }

    /** Το Intent με το οποίο μια Activity επιστρέφει τις επιλογές στην προηγούμενη (setResult). */
    public static Intent resultWith(SearchCriteria criteria) {
        return new Intent().putExtra(CRITERIA, criteria);
    }
}
