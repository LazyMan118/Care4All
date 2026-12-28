package gr.care4all.server;

import com.google.firebase.auth.AuthErrorCode;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.UserRecord;

import java.util.Collections;
import java.util.Set;

import gr.care4all.app.data.model.User;

/**
 * Οι λογαριασμοί που δεν δημιουργούνται από την εφαρμογή: μία επιχειρηματίας και ο διαχειριστής.
 * Υπάρχουν μόνο στον emulator και μόνο αν δοθεί κωδικός στη μεταβλητή CARE4ALL_DEMO_PASSWORD. Έτσι
 * κανένας κωδικός δεν γράφεται στον κώδικα.
 */
final class TestAccounts {

    /** Έχει τη Στοά, τη Σκάλα και τα δύο καταστήματα του Φάρου, όπως και στην έκδοση demo. */
    static final User OWNER = new User(3, "Ελένη", "Ρήγα", "eleni@example.com", null, false,
            Set.of(1, 2, 6));
    static final User ADMIN = new User(4, "Διαχειριστής", "Care4All", "admin@example.com", null,
            false, Collections.emptySet());

    private final FirebaseAuth auth;
    private final Accounts accounts;

    TestAccounts(FirebaseAuth auth, Accounts accounts) {
        this.auth = auth;
        this.accounts = accounts;
    }

    /**
     * Μπορεί να κληθεί σε κάθε εκκίνηση. Όσοι υπάρχουν ήδη κρατούν τον κωδικό τους, γιατί με την
     * αλλαγή του θα έληγε η σύνδεσή τους σε κάθε κινητό.
     */
    void prepare(String password) throws Exception {
        save("test-owner", OWNER, false, password);
        save("test-admin", ADMIN, true, password);
    }

    private void save(String uid, User user, boolean admin, String password) throws Exception {
        try {
            auth.getUser(uid);
        } catch (FirebaseAuthException e) {
            if (e.getAuthErrorCode() != AuthErrorCode.USER_NOT_FOUND) {
                throw e;
            }
            auth.createUser(new UserRecord.CreateRequest()
                    .setUid(uid).setEmail(user.getEmail()).setPassword(password));
        }
        accounts.save(uid, user, admin);
    }
}
