package gr.care4all.server;

import com.google.cloud.firestore.DocumentReference;

import org.json.JSONObject;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Map;

import gr.care4all.app.account.FavoriteJson;

/** Τα αγαπημένα κάθε χρήστη (πίνακας FAVORITES). Βρίσκονται μέσα στο δικό του έγγραφο. */
final class Favorites {

    private final CentralDatabase database;
    private final Clock clock;

    Favorites(CentralDatabase database, Clock clock) {
        this.database = database;
        this.clock = clock;
    }

    /** Αν το ίδιο αίτημα έρθει δύο φορές, η δεύτερη δεν αλλάζει τίποτα. */
    JSONObject change(Caller caller, JSONObject body) throws Exception {
        int branchId = body.getInt(FavoriteJson.BRANCH_ID);
        boolean saved = body.getBoolean(FavoriteJson.SAVED);
        return database.inTransaction(transaction -> {
            boolean known = CentralDatabase.read(transaction, database.user(caller.uid)).exists()
                    && CentralDatabase.read(transaction, database.branch(branchId)).exists();
            DocumentReference favorite = database.favorite(caller.uid, branchId);
            boolean exists = CentralDatabase.read(transaction, favorite).exists();
            if (!known) {
                throw ApiException.notFound();
            }
            if (saved && !exists) {
                transaction.create(favorite, Map.of(FavoriteJson.BRANCH_ID, branchId,
                        FavoriteJson.SAVED_AT, LocalDateTime.now(clock).toString()));
            } else if (!saved) {
                transaction.delete(favorite);
            }
            return new JSONObject();
        });
    }
}
