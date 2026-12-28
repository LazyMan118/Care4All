package gr.care4all.server;

import com.google.cloud.firestore.Transaction;

import org.json.JSONObject;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Collections;

import gr.care4all.app.booking.Actor;
import gr.care4all.app.booking.BookingDesk;
import gr.care4all.app.booking.BookingError;
import gr.care4all.app.booking.BookingJson;
import gr.care4all.app.booking.BookingRecord;
import gr.care4all.app.booking.BookingRequest;
import gr.care4all.app.booking.BookingResult;
import gr.care4all.app.data.model.BookingStatus;
import gr.care4all.app.data.model.User;
import gr.care4all.app.review.ReviewDraft;
import gr.care4all.app.review.ReviewError;
import gr.care4all.app.review.ReviewRecord;
import gr.care4all.app.review.ReviewRules;
import gr.care4all.app.search.VisitPlan;

/**
 * Τα αιτήματα των κρατήσεων. Κάθε μέθοδος είναι μία συναλλαγή: διαβάζει, ελέγχει ποιος ρωτά, αφήνει
 * το {@link BookingDesk} να εφαρμόσει τους κανόνες και επιστρέφει την κράτηση όπως έγινε.
 */
final class Bookings {

    /** Ό,τι κάνει μια ενέργεια σε κράτηση που υπάρχει ήδη. */
    private interface Change {
        BookingResult apply(BookingDesk desk, BookingRecord booking);
    }

    private static final String REQUEST_ID_FORMAT = "[A-Za-z0-9-]{1,64}";
    private static final int MAX_TERMS_LENGTH = 1000;

    private final CentralDatabase database;
    private final Accounts accounts;
    private final Clock clock;

    Bookings(CentralDatabase database, Accounts accounts, Clock clock) {
        this.database = database;
        this.accounts = accounts;
        this.clock = clock;
    }

    /** Αν ισχύει ακόμη ένα πρόγραμμα. Δεν κλείνει τίποτα και η απάντηση είναι κενή. */
    JSONObject check(Caller caller, JSONObject body) throws Exception {
        VisitPlan plan = readPlan(body);
        return database.inTransaction(transaction -> {
            BookingError error = deskFor(storeFor(transaction, caller)).check(plan);
            if (error != null) {
                throw ApiException.refused(error.name());
            }
            return new JSONObject();
        });
    }

    JSONObject confirm(Caller caller, JSONObject body) throws Exception {
        VisitPlan plan = readPlan(body);
        String requestId = body.getString(BookingJson.REQUEST_ID);
        String terms = body.getString(BookingJson.TERMS);
        boolean payInFull = body.getBoolean(BookingJson.PAY_IN_FULL);
        if (!requestId.matches(REQUEST_ID_FORMAT) || terms.length() > MAX_TERMS_LENGTH) {
            throw ApiException.invalidData();
        }
        return database.inTransaction(transaction -> {
            User customer = accounts.find(transaction, caller);
            return answer(deskFor(storeFor(transaction, caller)).confirm(
                    new BookingRequest(requestId, customer, plan, payInFull, terms)));
        });
    }

    JSONObject changeTime(Caller caller, JSONObject body) throws Exception {
        VisitPlan newPlan = readPlan(body);
        Actor actor = readActor(body);
        return change(caller, body, actor,
                (desk, booking) -> desk.changeTime(booking, newPlan, actor));
    }

    JSONObject cancel(Caller caller, JSONObject body) throws Exception {
        Actor actor = readActor(body);
        return change(caller, body, actor, (desk, booking) -> desk.cancel(booking, actor));
    }

    /** Άφιξη, ολοκλήρωση ή μη προσέλευση. Μόνο ο ιδιοκτήτης του καταστήματος τα δηλώνει. */
    JSONObject changeStatus(Caller caller, JSONObject body) throws Exception {
        BookingStatus newStatus = BookingStatus.valueOf(body.getString(BookingJson.STATUS));
        return change(caller, body, Actor.BRANCH,
                (desk, booking) -> desk.changeStatus(booking, newStatus));
    }

    private JSONObject change(Caller caller, JSONObject body, Actor actor, Change change)
            throws Exception {
        int bookingId = body.getInt(BookingJson.BOOKING_ID);
        return database.inTransaction(transaction -> {
            FirestoreBookingStore store = storeFor(transaction, caller);
            BookingRecord booking =
                    findOwn(store, accounts.find(transaction, caller), bookingId, actor);
            return answer(change.apply(deskFor(store), booking));
        });
    }

    /** Μία αξιολόγηση ανά ολοκληρωμένη επίσκεψη, μόνο από τον πελάτη της. */
    JSONObject review(Caller caller, JSONObject body) throws Exception {
        ReviewDraft draft = new ReviewDraft(body.getInt(BookingJson.BOOKING_ID),
                body.getInt(BookingJson.RATING), body.getString(BookingJson.COMMENT),
                Collections.emptyList());
        return database.inTransaction(transaction -> {
            FirestoreBookingStore store = storeFor(transaction, caller);
            BookingRecord booking = findOwn(store, accounts.find(transaction, caller),
                    draft.getBookingId(), Actor.CUSTOMER);
            ReviewError error = ReviewRules.findVisitError(
                    true, booking.status, booking.review != null);
            if (error == null) {
                error = ReviewRules.findContentError(draft);
            }
            if (error != null) {
                throw ApiException.refused(error.name());
            }
            booking.review = new ReviewRecord(
                    draft.getRating(), draft.getComment(), LocalDateTime.now(clock));
            store.saveReview(booking);
            return BookingJson.write(booking);
        });
    }

    // ----- Βοηθητικές μέθοδοι -----

    private FirestoreBookingStore storeFor(Transaction transaction, Caller caller) {
        return new FirestoreBookingStore(database, transaction, caller);
    }

    private BookingDesk deskFor(FirestoreBookingStore store) {
        return new BookingDesk(store, LocalDateTime.now(clock));
    }

    /**
     * Το αίτημα λέει με ποια ιδιότητα γίνεται, αλλά δεν το πιστεύουμε: ο πελάτης πρέπει να έχει
     * κάνει ο ίδιος την κράτηση και ο επιχειρηματίας να έχει το κατάστημά της. Για ξένη και για
     * ανύπαρκτη κράτηση η απάντηση είναι ίδια, ώστε να μη μαθαίνει κανείς ποιοι κωδικοί υπάρχουν.
     */
    private static BookingRecord findOwn(FirestoreBookingStore store, User user, int bookingId,
                                         Actor actor) {
        BookingRecord booking = store.find(bookingId);
        if (booking == null || !(actor == Actor.CUSTOMER
                ? booking.customerId == user.getId()
                : user.ownsBusiness(booking.businessId))) {
            throw ApiException.forbidden();
        }
        return booking;
    }

    private static VisitPlan readPlan(JSONObject body) {
        return BookingJson.readPlan(body.getJSONObject(BookingJson.PLAN));
    }

    private static Actor readActor(JSONObject body) {
        return Actor.valueOf(body.getString(BookingJson.ACTOR));
    }

    /** Με την απόρριψη σταματά και η συναλλαγή, άρα δεν έχει γραφτεί τίποτα. */
    private static JSONObject answer(BookingResult result) {
        if (!result.isSuccess()) {
            throw ApiException.refused(result.getError().name());
        }
        return BookingJson.write(result.getBooking());
    }
}
