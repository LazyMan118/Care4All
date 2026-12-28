package gr.care4all.app.data.repository;

import android.content.Context;

import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;

/** Έκδοση online: λογαριασμοί, κρατήσεις και κατάλογος από το Firebase και τον δικό μας server. */
final class BackendFactory {

    private BackendFactory() {
    }

    static Backend create(Context context, Device device, SettingsRepository settings) {
        return new OnlineBackend(device, connect(context));
    }

    /**
     * Με πραγματικό έργο Firebase τις ρυθμίσεις θα τις διάβαζε μόνο του από ένα αρχείο
     * google-services.json, πριν φτάσουμε εδώ. Εμείς δίνουμε στοιχεία που δεν είναι πραγματικά
     * κλειδιά: το έργο «demo-…» υπάρχει μόνο στους emulators.
     */
    private static FirebaseApp connect(Context context) {
        if (!FirebaseApp.getApps(context).isEmpty()) {
            return FirebaseApp.getInstance();
        }
        return FirebaseApp.initializeApp(context, new FirebaseOptions.Builder()
                .setProjectId("demo-care4all")
                .setApplicationId("1:1:android:1")
                .setApiKey("emulator-only")
                .build());
    }
}
