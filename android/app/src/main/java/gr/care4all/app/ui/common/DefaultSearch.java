package gr.care4all.app.ui.common;

import java.time.LocalDate;

import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.repository.RepositoryProvider;
import gr.care4all.app.search.SearchCriteria;

/** Τα κριτήρια με τα οποία ξεκινά μια αναζήτηση όταν η προηγούμενη οθόνη δεν έστειλε δικά της. */
public final class DefaultSearch {

    private DefaultSearch() {
    }

    /** Αρχικές τιμές για τη σημερινή ημέρα, με την ακτίνα που έχει οριστεί στο προφίλ. */
    public static SearchCriteria create() {
        int radiusKm = RepositoryProvider.getSettingsRepository().getCurrentDefaultRadiusKm();
        return SearchCriteria.createDefault(today()).withRadiusMeters(radiusKm * 1000);
    }

    /**
     * Για κατάστημα που ο χρήστης διάλεξε με το όνομά του, από τον κατάλογο, τον χάρτη ή τα
     * αγαπημένα. Δεν μεταφέρονται φίλτρα προηγούμενης αναζήτησης.
     */
    public static SearchCriteria forBranch(Branch branch) {
        return SearchCriteria.createForBranch(branch, today());
    }

    private static LocalDate today() {
        return LocalDate.now(RepositoryProvider.getClock());
    }
}
