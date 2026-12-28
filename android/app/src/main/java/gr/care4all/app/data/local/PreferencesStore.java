package gr.care4all.app.data.local;

import androidx.annotation.OptIn;
import androidx.datastore.preferences.core.MutablePreferences;
import androidx.datastore.preferences.core.Preferences;
import androidx.datastore.rxjava3.RxDataStore;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import io.reactivex.rxjava3.core.Single;
import kotlinx.coroutines.ExperimentalCoroutinesApi;

/**
 * Απλές ρυθμίσεις στην Preferences DataStore, ένα μικρό αρχείο με ζεύγη «κλειδί - τιμή».
 *
 * Το αρχείο διαβάζεται μία φορά στην εκκίνηση. Μετά οι οθόνες διαβάζουν από τη μνήμη, μέσω LiveData,
 * και κάθε αλλαγή γράφεται αμέσως και στο αρχείο. Η κλάση χρησιμοποιείται μόνο από το κύριο νήμα.
 *
 * Σε Java η DataStore δουλεύει με RxJava: το Single είναι ένα αποτέλεσμα που έρχεται αργότερα. Το
 * OptIn δηλώνει ότι γνωρίζουμε πως βασίζεται σε API των coroutines που θεωρείται ακόμη πειραματικό.
 */
@OptIn(markerClass = ExperimentalCoroutinesApi.class)
public class PreferencesStore {

    private final RxDataStore<Preferences> dataStore;
    private final MutableLiveData<Preferences> current;

    /**
     * Περιμένει την ανάγνωση του αρχείου. Έτσι το θέμα και ο χρήστης είναι γνωστά πριν ζωγραφιστεί
     * η πρώτη οθόνη.
     */
    public PreferencesStore(RxDataStore<Preferences> dataStore) {
        this.dataStore = dataStore;
        this.current = new MutableLiveData<>(dataStore.data().blockingFirst());
    }

    public <T> T get(Preferences.Key<T> key, T defaultValue) {
        return valueOf(current.getValue(), key, defaultValue);
    }

    /** Το distinctUntilChanged δεν ενημερώνει όταν άλλαξε κάποια άλλη ρύθμιση του αρχείου. */
    public <T> LiveData<T> observe(Preferences.Key<T> key, T defaultValue) {
        return Transformations.distinctUntilChanged(Transformations.map(
                current, preferences -> valueOf(preferences, key, defaultValue)));
    }

    /** Οι οθόνες ενημερώνονται αμέσως και η εγγραφή στο αρχείο γίνεται σε άλλο νήμα. */
    public <T> void save(Preferences.Key<T> key, T value) {
        MutablePreferences changed = current.getValue().toMutablePreferences();
        changed.set(key, value);
        current.setValue(changed);
        dataStore.updateDataAsync(previous -> Single.just(changed));
    }

    /** Περιμένει όσες εγγραφές εκκρεμούν και αφήνει το αρχείο, ώστε να μπορεί να ανοίξει ξανά. */
    public void close() {
        dataStore.updateDataAsync(Single::just).ignoreElement().blockingAwait();
        dataStore.dispose();
        dataStore.shutdownComplete().blockingAwait();
    }

    private static <T> T valueOf(Preferences preferences, Preferences.Key<T> key,
                                 T defaultValue) {
        T value = preferences.get(key);
        return value == null ? defaultValue : value;
    }
}
