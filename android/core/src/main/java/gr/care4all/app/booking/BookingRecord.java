package gr.care4all.app.booking;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import gr.care4all.app.data.model.BookingStatus;
import gr.care4all.app.review.ReviewRecord;
import gr.care4all.app.search.BusyTime;

/**
 * Μία κράτηση όπως αποθηκεύεται (πίνακας BOOKINGS), σε απλή Java και χωρίς καμία βάση.
 *
 * Ο server τη γράφει στη Firestore και το κινητό στη Room. Αλλάζει μόνο από το {@link BookingDesk}.
 */
public final class BookingRecord {

    /** Το δίνει η βάση όταν αποθηκευτεί για πρώτη φορά. */
    public int id;
    /**
     * Το αυξάνει ο server σε κάθε αλλαγή. Αν δύο αντίγραφα φτάσουν στο κινητό με ανάποδη σειρά, από
     * εδώ φαίνεται ποιο είναι το νεότερο.
     */
    public int version;
    public String requestId;
    public int customerId;
    public String customerName;
    public int branchId;
    /** Η επιχείρηση του καταστήματος. Ο ιδιοκτήτης της βλέπει την κράτηση. */
    public int businessId;
    public BookingStatus status = BookingStatus.CONFIRMED;

    /** Τα ποσά σε λεπτά του ευρώ, όπως συμφωνήθηκαν. */
    public int totalCents;
    public int paidCents;
    public int refundedCents;
    public int lateFeeCents;
    /** Οι όροι όπως τους είδε ο πελάτης. */
    public String terms;

    public LocalDateTime createdAt;
    /** Πότε άλλαξε ώρα ο πελάτης ή null. Αλλαγή από το κατάστημα δεν γράφεται εδώ. */
    public LocalDateTime changedAt;
    public LocalDateTime cancelledAt;
    public Actor cancelledBy;

    /** Οι υπηρεσίες με τη σειρά που θα γίνουν. */
    public List<BookingLine> lines = new ArrayList<>();
    /** Η αξιολόγηση του πελάτη ή null. */
    public ReviewRecord review;

    public LocalDateTime getStart() {
        return lines.get(0).startsAt;
    }

    /** Όσα διαστήματα κρατά στους επαγγελματίες. Μετά από ακύρωση, κανένα. */
    public List<BusyTime> getBusyTimes() {
        List<BusyTime> times = new ArrayList<>();
        if (status.holdsTime()) {
            for (BookingLine line : lines) {
                times.add(new BusyTime(line.employeeId, line.startsAt, line.endsAt));
            }
        }
        return times;
    }
}
