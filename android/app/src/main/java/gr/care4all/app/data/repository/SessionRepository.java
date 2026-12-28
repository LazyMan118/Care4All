package gr.care4all.app.data.repository;

import androidx.datastore.preferences.core.Preferences;
import androidx.datastore.preferences.core.PreferencesKeys;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import gr.care4all.app.data.local.PreferencesStore;
import gr.care4all.app.data.local.UserDao;
import gr.care4all.app.data.model.User;

/**
 * Ποιος χρησιμοποιεί την εφαρμογή αυτή τη στιγμή.
 *
 * Στις ρυθμίσεις μένει μόνο το id του, ώστε να παραμένει συνδεδεμένος μετά το κλείσιμο της
 * εφαρμογής. Το όνομα και τα υπόλοιπα στοιχεία διαβάζονται από το αντίγραφο της Room.
 */
public class SessionRepository {

    /** Το «id» του επισκέπτη. Κανένας χρήστης δεν έχει το 0. */
    public static final int GUEST = 0;
    private static final Preferences.Key<Integer> USER_ID = PreferencesKeys.intKey("user_id");

    private final PreferencesStore preferences;
    private final LiveData<Integer> userId;
    private final LiveData<User> user;
    private final MutableLiveData<Boolean> expired = new MutableLiveData<>(false);

    public SessionRepository(PreferencesStore preferences, UserDao userDao) {
        this.preferences = preferences;
        this.userId = preferences.observe(USER_ID, GUEST);
        // Όταν αλλάξει ο χρήστης, η switchMap παύει να παρακολουθεί τον προηγούμενο.
        this.user = Transformations.switchMap(userId, id -> id == GUEST
                ? new MutableLiveData<>(null)
                : Transformations.map(userDao.observe(id),
                        saved -> saved == null ? null : saved.toUser()));
    }

    /** Ο συνδεδεμένος χρήστης ή null για τον επισκέπτη. Αλλάζει και όταν αλλάξει το προφίλ του. */
    public LiveData<User> getUser() {
        return user;
    }

    /** Για όσους χρειάζονται μόνο το ποιος είναι και όχι τα στοιχεία του. */
    public LiveData<Integer> getUserId() {
        return userId;
    }

    /** Η ίδια πληροφορία, μόνο για αυτή τη στιγμή. */
    public int getCurrentUserId() {
        return preferences.get(USER_ID, GUEST);
    }

    public boolean isSignedIn() {
        return getCurrentUserId() != GUEST;
    }

    /** Καλείται μόνο από το AccountRepository, αφού βεβαιωθεί ποιος είναι ο χρήστης. */
    public void start(int newUserId) {
        preferences.save(USER_ID, newUserId);
    }

    public void end() {
        preferences.save(USER_ID, GUEST);
    }

    /** Τέλος της σύνδεσης χωρίς να το ζητήσει ο χρήστης, π.χ. άλλαξε κωδικό από άλλη συσκευή. */
    public void expire() {
        end();
        expired.setValue(true);
    }

    /** Γίνεται true τη στιγμή που έληξε η σύνδεση, ώστε να το μάθει ο χρήστης όπου κι αν είναι. */
    public LiveData<Boolean> hasExpired() {
        return expired;
    }
}
