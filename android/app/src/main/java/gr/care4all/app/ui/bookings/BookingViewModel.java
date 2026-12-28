package gr.care4all.app.ui.bookings;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.ViewModel;

import java.time.LocalDateTime;

import gr.care4all.app.booking.Actor;
import gr.care4all.app.booking.BookingResult;
import gr.care4all.app.data.local.Booking;
import gr.care4all.app.data.repository.BookingRepository;
import gr.care4all.app.data.repository.RepositoryProvider;
import gr.care4all.app.search.SearchCriteria;
import gr.care4all.app.ui.common.BookingExtras;
import gr.care4all.app.ui.common.DefaultSearch;

/** Παρακολουθεί μία κράτηση. Το χρησιμοποιούν η επιβεβαίωση (C11) και τα στοιχεία (C26). */
public class BookingViewModel extends ViewModel {

    private static final String STATE_NOTIFIED = "notified";

    private final BookingRepository repository = RepositoryProvider.getBookingRepository();
    private final SavedStateHandle savedState;
    private final int bookingId;
    private final LiveData<Booking> booking;
    private final MutableLiveData<Boolean> cancelling = new MutableLiveData<>(false);
    private final MutableLiveData<BookingResult> cancelResult = new MutableLiveData<>();

    public BookingViewModel(SavedStateHandle savedState) {
        this.savedState = savedState;
        bookingId = savedState.get(BookingExtras.BOOKING_ID);
        booking = OwnBooking.observe(bookingId);
    }

    /** Η κράτηση ή null αν ανήκει σε άλλον χρήστη. */
    LiveData<Booking> getBooking() {
        return booking;
    }

    /** Αν η επιβεβαίωση έχει ήδη σταλεί. Χωρίς αυτό, κάθε περιστροφή θα έστελνε κι άλλη. */
    boolean isNotified() {
        return Boolean.TRUE.equals(savedState.get(STATE_NOTIFIED));
    }

    void setNotified() {
        savedState.set(STATE_NOTIFIED, true);
    }

    /** true από την επιβεβαίωση της ακύρωσης μέχρι την απάντηση. */
    LiveData<Boolean> isCancelling() {
        return cancelling;
    }

    /** Η απάντηση στην ακύρωση ή null όσο δεν υπάρχει νέα. */
    LiveData<BookingResult> getCancelResult() {
        return cancelResult;
    }

    void clearCancelResult() {
        cancelResult.setValue(null);
    }

    LocalDateTime getNow() {
        return LocalDateTime.now(RepositoryProvider.getClock());
    }

    /** Δεύτερη ακύρωση δεν γίνεται ποτέ: την απορρίπτει και το repository. */
    void cancel() {
        cancelling.setValue(true);
        repository.cancel(bookingId, Actor.CUSTOMER, result -> {
            cancelling.setValue(false);
            cancelResult.setValue(result);
        });
    }

    /** Οι ίδιες υπηρεσίες σε νέα ημερομηνία. Τιμές και ώρες υπολογίζονται από την αρχή. */
    SearchCriteria createRepeatCriteria() {
        return DefaultSearch.create().withServiceIds(booking.getValue().getServiceIds());
    }
}
