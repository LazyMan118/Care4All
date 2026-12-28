package gr.care4all.server;

import com.google.auth.oauth2.AccessToken;
import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseOptions;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;

/**
 * Η σύνδεση με τους emulators του Firebase, που τρέχουν στον ίδιο υπολογιστή. Δεν υπάρχει κλειδί,
 * λογαριασμός ή χρέωση και κανένα δεδομένο δεν φεύγει από τον υπολογιστή.
 */
final class Emulators {

    /** Τα έργα που αρχίζουν με «demo-» υπάρχουν μόνο στους emulators, ποτέ στο cloud. */
    static final String PROJECT_ID = "demo-care4all";
    static final String AUTH_HOST = "FIREBASE_AUTH_EMULATOR_HOST";
    static final String FIRESTORE_HOST = "FIRESTORE_EMULATOR_HOST";

    private Emulators() {
    }

    /** Αν δεν ξέρουμε πού είναι οι emulators, σταματάμε. Έτσι δεν καλείται ποτέ το cloud. */
    static boolean areConfigured() {
        return System.getenv(AUTH_HOST) != null && System.getenv(FIRESTORE_HOST) != null;
    }

    static FirebaseOptions createOptions() {
        if (!areConfigured()) {
            throw new IllegalStateException("Λείπει η μεταβλητή " + AUTH_HOST
                    + " ή " + FIRESTORE_HOST);
        }
        return FirebaseOptions.builder()
                .setProjectId(PROJECT_ID)
                .setCredentials(createCredentials())
                .build();
    }

    /** Ο emulator δέχεται τη λέξη «owner» αντί για πραγματικό κλειδί. Στο cloud δεν ισχύει. */
    private static GoogleCredentials createCredentials() {
        Date farFuture = Date.from(Instant.now().plus(3650, ChronoUnit.DAYS));
        return GoogleCredentials.create(new AccessToken("owner", farFuture));
    }
}
