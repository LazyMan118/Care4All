package gr.care4all.app.data.repository;

import androidx.lifecycle.LiveData;

import java.util.List;
import java.util.function.Consumer;

import gr.care4all.app.booking.Actor;
import gr.care4all.app.booking.BookingError;
import gr.care4all.app.booking.BookingRequest;
import gr.care4all.app.booking.BookingResult;
import gr.care4all.app.data.local.Booking;
import gr.care4all.app.data.local.BookingDao;
import gr.care4all.app.data.model.BookingStatus;
import gr.care4all.app.search.BusyTime;
import gr.care4all.app.search.VisitPlan;

/**
 * Ό,τι χρειάζονται οι οθόνες για τις κρατήσεις.
 *
 * Η ανάγνωση είναι ίδια σε όλες τις εκδόσεις: οι οθόνες διαβάζουν πάντα από τη Room. Τα LiveData
 * στέλνουν νέα τιμή μετά από κάθε αλλαγή, άρα μια νέα κράτηση φαίνεται αμέσως παντού. Διαφέρει το
 * ποιος αποφασίζει. Στην demo η υποκλάση LocalBookingRepository κάνει τους ελέγχους στο κινητό και
 * στην online η OnlineBookingRepository ρωτά τον server.
 */
public abstract class BookingRepository {

    private final BookingDao dao;

    protected BookingRepository(BookingDao dao) {
        this.dao = dao;
    }

    // ----- Ανάγνωση -----

    public LiveData<List<Booking>> getBookings(int userId) {
        return dao.observeBookings(userId);
    }

    /** Οι κρατήσεις όλων των πελατών σε αυτά τα καταστήματα, για την οθόνη του επιχειρηματία. */
    public LiveData<List<Booking>> getBranchBookings(List<Integer> branchIds) {
        return dao.observeBranchBookings(branchIds);
    }

    public LiveData<Booking> getBooking(int bookingId) {
        return dao.observeBooking(bookingId);
    }

    /** Περιμένει την απάντηση της βάσης, άρα καλείται μόνο από νήμα παρασκηνίου. */
    public Booking findBooking(int bookingId) {
        return dao.findBooking(bookingId);
    }

    /** Οι ώρες που έχουν ήδη δεσμευτεί από κρατήσεις οποιουδήποτε χρήστη. */
    public abstract LiveData<List<BusyTime>> getBusyTimes();

    // ----- Ενέργειες. Κάθε onResult καλείται στο κύριο νήμα. -----

    /**
     * Ελέγχει αν το πρόγραμμα ισχύει ακόμη, χωρίς να κλείσει τίποτα.
     *
     * @param onResult παίρνει null αν ισχύει, αλλιώς τον λόγο που δεν γίνεται πια
     */
    public abstract void check(VisitPlan plan, Consumer<BookingError> onResult);

    /** Ελέγχει ξανά τη διαθεσιμότητα και αποθηκεύει. */
    public abstract void confirm(BookingRequest request, Consumer<BookingResult> onResult);

    /** Μεταφέρει την κράτηση σε νέα ώρα. Αν αποτύχει, η αρχική κράτηση μένει όπως ήταν. */
    public abstract void changeTime(int bookingId, VisitPlan newPlan, Actor actor,
                                    Consumer<BookingResult> onResult);

    public abstract void cancel(int bookingId, Actor actor, Consumer<BookingResult> onResult);

    /** Δήλωση του καταστήματος: άφιξη, ολοκλήρωση ή μη προσέλευση. Ο πελάτης δεν την καλεί ποτέ. */
    public abstract void changeStatus(int bookingId, BookingStatus newStatus,
                                      Consumer<BookingResult> onResult);
}
