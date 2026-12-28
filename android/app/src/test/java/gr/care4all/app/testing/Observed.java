package gr.care4all.app.testing;

import androidx.lifecycle.LiveData;

import java.util.function.Predicate;

/** Παρακολουθεί ένα LiveData όπως μια ανοιχτή οθόνη, ώστε το test να περιμένει την τιμή του. */
public final class Observed<T> {

    private T value;

    public Observed(LiveData<T> liveData) {
        liveData.observeForever(newValue -> value = newValue);
    }

    /** Επιστρέφει την πρώτη τιμή που ικανοποιεί τη συνθήκη. */
    public T await(Predicate<T> condition) {
        Screens.waitUntil(() -> value != null && condition.test(value));
        return value;
    }

    public T get() {
        return value;
    }
}
