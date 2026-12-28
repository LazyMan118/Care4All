package gr.care4all.app.data;

import android.util.Log;

import java.util.concurrent.ExecutionException;

/**
 * Γράφει στο Logcat τι δεν πήγε καλά, με την ίδια ετικέτα από όλη την εφαρμογή. Στο Android Studio
 * φαίνονται με το φίλτρο «tag:Care4All».
 *
 * Γράφονται μόνο σταθερές λέξεις και το είδος του σφάλματος. Ποτέ το μήνυμά του, γιατί μπορεί να
 * περιέχει email, διεύθυνση ή άλλο προσωπικό στοιχείο.
 */
public final class Diagnostics {

    private static final String TAG = "Care4All";

    private Diagnostics() {
    }

    /**
     * @param place πού συνέβη, π.χ. «CheckoutActivity»
     * @param code  η σταθερή λέξη που εξηγεί τον λόγο, π.χ. «SLOT_NOT_AVAILABLE»
     */
    public static void report(String place, String code) {
        Log.w(TAG, place + ": " + code);
    }

    public static void report(String place, Throwable error) {
        report(place, nameOf(error));
    }

    /** Το είδος του σφάλματος. Η Tasks.await κλείνει το πραγματικό μέσα σε ExecutionException. */
    public static String nameOf(Throwable error) {
        Throwable cause = error instanceof ExecutionException && error.getCause() != null
                ? error.getCause() : error;
        return cause.getClass().getSimpleName();
    }
}
