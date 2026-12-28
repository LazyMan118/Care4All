package gr.care4all.app.data.repository;

import androidx.lifecycle.LiveData;

/**
 * Ό,τι διαφέρει ανάμεσα στις δύο εκδόσεις της εφαρμογής.
 *
 * Στην demo όλα γίνονται μέσα στο κινητό και στην online τα αποφασίζουν η υπηρεσία ταυτοποίησης και
 * ο server. Κάθε έκδοση έχει τη δική της κλάση BackendFactory, στους φακέλους src/demo και
 * src/online. Οι οθόνες και οι κανόνες είναι κοινοί.
 */
public interface Backend {

    /** true για την αυτόνομη επίδειξη, χωρίς κωδικούς και χωρίς server. */
    boolean isDemo();

    AccountRepository getAccountRepository();

    BranchRepository getBranchRepository();

    BookingRepository getBookingRepository();

    FavoriteRepository getFavoriteRepository();

    ReviewRepository getReviewRepository();

    /** Αν τα δεδομένα των οθονών είναι ενημερωμένα και από πότε. */
    LiveData<SyncStatus> getSyncStatus();
}
