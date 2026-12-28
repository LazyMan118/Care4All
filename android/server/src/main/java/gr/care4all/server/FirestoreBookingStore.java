package gr.care4all.server;

import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Transaction;

import org.json.JSONObject;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import gr.care4all.app.booking.BookingJson;
import gr.care4all.app.booking.BookingRecord;
import gr.care4all.app.booking.BookingStore;
import gr.care4all.app.catalog.CatalogJson;
import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.BranchRating;
import gr.care4all.app.review.ReviewRules;
import gr.care4all.app.search.BusyDayJson;
import gr.care4all.app.search.BusyTime;
import gr.care4all.app.search.VisitPlan;

/**
 * Δίνει στους κοινούς κανόνες των κρατήσεων όσα χρειάζονται από τη Firestore. Ζει όσο μία
 * συναλλαγή.
 *
 * Δύο πελάτες δεν μπορούν να πάρουν την ίδια ώρα χάρη στα έγγραφα employee_days: κάθε κράτηση
 * διαβάζει και ξαναγράφει την ημέρα των επαγγελματιών της. Αν δύο συναλλαγές αλλάζουν την ίδια
 * ημέρα, η Firestore ολοκληρώνει τη μία και επαναλαμβάνει την άλλη. Στην επανάληψη ο έλεγχος
 * βλέπει πια την πρώτη κράτηση και απορρίπτει κάθε επικάλυψη, ακόμη και μερική.
 */
final class FirestoreBookingStore implements BookingStore {

    /**
     * Μέχρι εδώ φτάνουν οι επισκέψεις των δοκιμαστικών καταλόγων. Η πρώτη κράτηση ενός χρήστη είναι
     * η CA-2907, όπως και στην έκδοση demo.
     */
    static final int LAST_RESERVED_ID = 2906;

    private final CentralDatabase database;
    private final Transaction transaction;
    private final Caller caller;
    /** Όσες ημέρες επαγγελματιών διαβάστηκαν, για να γραφτούν πίσω αλλαγμένες. */
    private final Map<DocumentReference, Day> days = new HashMap<>();

    /** Μία ημέρα ενός επαγγελματία. */
    private static final class Day {
        final int employeeId;
        final LocalDate date;
        final List<BusyTime> times = new ArrayList<>();

        Day(int employeeId, LocalDate date) {
            this.employeeId = employeeId;
            this.date = date;
        }
    }

    FirestoreBookingStore(CentralDatabase database, Transaction transaction, Caller caller) {
        this.database = database;
        this.transaction = transaction;
        this.caller = caller;
    }

    // ----- Ανάγνωση -----

    /** null αν δεν υπάρχει. */
    BookingRecord find(int bookingId) {
        DocumentSnapshot saved = read(database.booking(bookingId));
        return saved.exists() ? BookingJson.read(new JSONObject(saved.getData())) : null;
    }

    @Override
    public BookingRecord findByRequest(String requestId) {
        DocumentSnapshot request = read(database.bookingRequest(caller.uid, requestId));
        return request.exists()
                ? find(request.getLong(BookingJson.BOOKING_ID).intValue()) : null;
    }

    @Override
    public Branch findBranch(int branchId) {
        DocumentSnapshot saved = read(database.branch(branchId));
        return Boolean.TRUE.equals(saved.getBoolean(CatalogJson.IS_PUBLISHED))
                ? CatalogJson.readBranch(new JSONObject(saved.getData())) : null;
    }

    @Override
    public String findServiceName(int serviceId) {
        return read(database.service(serviceId)).getString(CatalogJson.NAME);
    }

    @Override
    public List<BusyTime> findBusyTimes(VisitPlan plan) {
        plan.getBusyTimes().forEach(this::dayOf);
        List<BusyTime> found = new ArrayList<>();
        for (Day day : days.values()) {
            found.addAll(day.times);
        }
        return found;
    }

    /** Η ημέρα του επαγγελματία στην οποία ανήκει το διάστημα. Διαβάζεται μία φορά. */
    private Day dayOf(BusyTime time) {
        LocalDate date = time.getStart().toLocalDate();
        return days.computeIfAbsent(database.employeeDay(time.getEmployeeId(), date), document -> {
            Day day = new Day(time.getEmployeeId(), date);
            DocumentSnapshot saved = read(document);
            if (saved.exists()) {
                day.times.addAll(BusyDayJson.read(new JSONObject(saved.getData())));
            }
            return day;
        });
    }

    // ----- Εγγραφή. Η Firestore απαιτεί όλες οι αναγνώσεις της συναλλαγής να προηγούνται. -----

    @Override
    public void insert(BookingRecord booking) {
        DocumentReference counter = database.counter("bookings");
        Long lastId = read(counter).getLong("last");
        Branch branch = findBranch(booking.branchId);
        moveTimes(new ArrayList<>(), booking.getBusyTimes());

        booking.id = (lastId == null ? LAST_RESERVED_ID : lastId.intValue()) + 1;
        booking.version = 1;
        transaction.set(counter, Map.of("last", booking.id));
        transaction.create(database.booking(booking.id),
                toDocument(booking, caller.uid, branch));
        transaction.create(database.bookingRequest(caller.uid, booking.requestId),
                Map.of(BookingJson.BOOKING_ID, booking.id));
        saveDays();
    }

    /** Ολόκληρο το έγγραφο μιας νέας κράτησης: τα πεδία του BookingJson και άλλα δύο. */
    static Map<String, Object> toDocument(BookingRecord booking, String customerUid,
                                          Branch branch) {
        Map<String, Object> document = BookingJson.write(booking).toMap();
        // Από αυτό καταλαβαίνουν οι κανόνες της Firestore ποιος πελάτης επιτρέπεται να τη διαβάσει.
        document.put("customer_uid", customerUid);
        // Το κατάστημα μπορεί αργότερα να αποσυρθεί, αλλά ο πελάτης πρέπει να ξέρει πού πήγε.
        document.put(BookingJson.BRANCH, CatalogJson.writeSummary(branch).toMap());
        return document;
    }

    @Override
    public void update(BookingRecord booking, List<BusyTime> oldTimes) {
        moveTimes(oldTimes, booking.getBusyTimes());
        save(booking);
        saveDays();
    }

    /**
     * Η αξιολόγηση γράφεται στην κράτηση και μαζί, χωρίς το επώνυμο, στο κατάστημα, όπου τη βλέπουν
     * όλοι. Αν την ίδια στιγμή γράψει κι άλλος για το ίδιο κατάστημα, η Firestore επαναλαμβάνει τη
     * μία συναλλαγή, άρα στον μέσο όρο μετρούν και οι δύο.
     */
    void saveReview(BookingRecord booking) {
        DocumentReference document = database.branch(booking.branchId);
        BranchRating rating = CatalogJson.readBranch(
                new JSONObject(read(document).getData())).getRating();
        save(booking);
        transaction.update(document, CatalogJson.writeRating(rating.with(
                ReviewRules.publish(booking.customerName, booking.review))).toMap());
    }

    /** Αλλάζει μόνο τα πεδία του BookingJson. Το customer_uid μένει στη θέση του. */
    private void save(BookingRecord booking) {
        booking.version++;
        transaction.update(database.booking(booking.id), BookingJson.write(booking).toMap());
    }

    private void moveTimes(List<BusyTime> oldTimes, List<BusyTime> newTimes) {
        for (BusyTime time : oldTimes) {
            dayOf(time).times.remove(time);
        }
        for (BusyTime time : newTimes) {
            dayOf(time).times.add(time);
        }
    }

    private void saveDays() {
        days.forEach((document, day) -> transaction.set(document,
                BusyDayJson.write(day.employeeId, day.date, day.times).toMap()));
    }

    /** Το σφάλμα της Firestore φεύγει όπως είναι, γιατί από αυτό κρίνει αν θα δοκιμάσει ξανά. */
    private DocumentSnapshot read(DocumentReference document) {
        try {
            return CentralDatabase.read(transaction, document);
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
