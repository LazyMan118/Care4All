package gr.care4all.server;

import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Transaction;

import org.json.JSONObject;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import gr.care4all.app.account.ProfileForm;
import gr.care4all.app.account.UserJson;
import gr.care4all.app.data.model.User;

/**
 * Τα προφίλ των χρηστών (συλλογή users, πίνακας USERS). Κάθε έγγραφο έχει για όνομα το uid που
 * έδωσε το Firebase Authentication. Ο κωδικός πρόσβασης δεν φτάνει ποτέ εδώ.
 */
final class Accounts {

    private static final String IS_ADMIN = "is_admin";
    /** Τα μικρότερα id έχουν οι έτοιμοι χρήστες και οι φανταστικοί πελάτες του καταλόγου. */
    private static final int LAST_RESERVED_ID = 1000;

    private final CentralDatabase database;
    private final Clock clock;

    Accounts(CentralDatabase database, Clock clock) {
        this.database = database;
        this.clock = clock;
    }

    /** @throws ApiException 404 αν η εγγραφή του δεν ολοκληρώθηκε ποτέ */
    User find(Caller caller) throws Exception {
        return toUser(CentralDatabase.await(database.user(caller.uid).get()));
    }

    /** Το ίδιο, μέσα στη συναλλαγή μιας άλλης ενέργειας. */
    User find(Transaction transaction, Caller caller) throws Exception {
        return toUser(CentralDatabase.read(transaction, database.user(caller.uid)));
    }

    /** @throws ApiException 403 αν δεν είναι ο διαχειριστής */
    void requireAdmin(Transaction transaction, Caller caller) throws Exception {
        DocumentSnapshot saved =
                CentralDatabase.read(transaction, database.user(caller.uid));
        if (!Boolean.TRUE.equals(saved.getBoolean(IS_ADMIN))) {
            throw ApiException.forbidden();
        }
    }

    /**
     * Το δεύτερο βήμα της εγγραφής: το Firebase έχει ήδη τον λογαριασμό και εδώ αποκτά προφίλ. Αν
     * το αίτημα σταλεί ξανά, π.χ. επειδή χάθηκε η απάντηση, επιστρέφεται το προφίλ που υπάρχει.
     *
     * Δημιουργεί μόνο πελάτες. Ό,τι άλλο κι αν γράφει το αίτημα, δεν διαβάζεται.
     */
    User create(Caller caller, ProfileForm form) throws Exception {
        check(form);
        return database.inTransaction(transaction -> {
            DocumentReference account = database.user(caller.uid);
            DocumentSnapshot saved = CentralDatabase.read(transaction, account);
            if (saved.exists()) {
                return toUser(saved);
            }
            DocumentReference counter = database.counter("users");
            Long lastId = CentralDatabase.read(transaction, counter).getLong("last");
            int userId = (lastId == null ? LAST_RESERVED_ID : lastId.intValue()) + 1;

            User user = new User(userId, form.getFirstName(), form.getLastName(), caller.email,
                    form.getPhone(), form.hasAcceptedOffers(), Collections.emptySet());
            transaction.set(counter, Map.of("last", userId));
            transaction.create(account, toDocument(user, false));
            return user;
        });
    }

    User update(Caller caller, ProfileForm form) throws Exception {
        check(form);
        return database.inTransaction(transaction -> {
            DocumentReference account = database.user(caller.uid);
            User updated = form.applyTo(find(transaction, caller));
            // Στο Map.of δεν επιτρέπεται null, ενώ το τηλέφωνο μπορεί να λείπει.
            Map<String, Object> changes = new HashMap<>();
            changes.put(UserJson.FIRST_NAME, updated.getFirstName());
            changes.put(UserJson.LAST_NAME, updated.getLastName());
            changes.put(UserJson.PHONE, updated.getPhone());
            changes.put(UserJson.OFFERS, updated.hasAcceptedOffers());
            transaction.update(account, changes);
            return updated;
        });
    }

    /** Για τους έτοιμους χρήστες των δοκιμών. Δεν καλείται από κανένα αίτημα. */
    void save(String uid, User user, boolean admin) throws Exception {
        CentralDatabase.await(database.user(uid).set(toDocument(user, admin)));
    }

    /** Το κινητό έκανε ήδη τον ίδιο έλεγχο, αλλά ένα αίτημα μπορεί να μην ήρθε από την εφαρμογή. */
    private static void check(ProfileForm form) {
        if (!form.findInvalidFields().isEmpty()) {
            throw ApiException.invalidData();
        }
    }

    private Map<String, Object> toDocument(User user, boolean admin) {
        Map<String, Object> document = UserJson.write(user).toMap();
        document.put(IS_ADMIN, admin);
        document.put("created_at", LocalDateTime.now(clock).toString());
        return document;
    }

    private static User toUser(DocumentSnapshot document) {
        if (!document.exists()) {
            throw ApiException.notFound();
        }
        return UserJson.read(new JSONObject(document.getData()));
    }
}
