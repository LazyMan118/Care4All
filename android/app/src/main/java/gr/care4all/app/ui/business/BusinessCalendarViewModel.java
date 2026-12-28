package gr.care4all.app.ui.business;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.Transformations;
import androidx.lifecycle.ViewModel;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import gr.care4all.app.booking.BookingLists;
import gr.care4all.app.data.local.Booking;
import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.Service;
import gr.care4all.app.data.repository.RepositoryProvider;

/**
 * Το πρόγραμμα ενός καταστήματος για μία ημέρα. Διαβάζει τις ίδιες κρατήσεις με τον πελάτη, από το
 * ίδιο repository, άρα κάθε αλλαγή φαίνεται και στις δύο πλευρές.
 */
public class BusinessCalendarViewModel extends ViewModel {

    private static final String STATE_BRANCH = "branch";
    private static final String STATE_DATE = "date";

    private final SavedStateHandle savedState;
    private final LiveData<List<Branch>> ownBranches = OwnBranches.observe();
    private final LiveData<List<Booking>> bookings = Transformations.switchMap(ownBranches,
            branches -> RepositoryProvider.getBookingRepository()
                    .getBranchBookings(OwnBranches.idsOf(branches)));
    private final MediatorLiveData<BusinessCalendarState> state = new MediatorLiveData<>();

    public BusinessCalendarViewModel(SavedStateHandle savedState) {
        this.savedState = savedState;
        state.addSource(bookings, value -> update());
    }

    /** Κενή λίστα σημαίνει ότι ο χρήστης δεν έχει επιχείρηση και η οθόνη κλείνει. */
    LiveData<List<Branch>> getOwnBranches() {
        return ownBranches;
    }

    LiveData<BusinessCalendarState> getState() {
        return state;
    }

    LiveData<List<Service>> getServices() {
        return RepositoryProvider.getBranchRepository().getServices();
    }

    LocalDateTime getNow() {
        return LocalDateTime.now(RepositoryProvider.getClock());
    }

    void setBranch(int branchId) {
        savedState.set(STATE_BRANCH, branchId);
        update();
    }

    void setDate(LocalDate date) {
        savedState.set(STATE_DATE, date);
        update();
    }

    void showToday() {
        setDate(getNow().toLocalDate());
    }

    void showPreviousWeek() {
        setDate(state.getValue().date.minusWeeks(1));
    }

    void showNextWeek() {
        setDate(state.getValue().date.plusWeeks(1));
    }

    /** Δεν κάνει τίποτα μέχρι να φτάσουν οι κρατήσεις των καταστημάτων. */
    private void update() {
        if (bookings.getValue() == null || ownBranches.getValue().isEmpty()) {
            return;
        }
        if (!savedState.contains(STATE_BRANCH)) {
            chooseFirstDay();
        }
        int branchId = savedState.get(STATE_BRANCH);
        LocalDate date = savedState.get(STATE_DATE);
        state.setValue(new BusinessCalendarState(ownBranches.getValue(), branchId, date,
                BookingLists.ofBranchOn(bookings.getValue(), branchId, date)));
    }

    /** Ανοίγει στο επόμενο ραντεβού. Αν δεν υπάρχει, στο πρώτο κατάστημα και στη σημερινή ημέρα. */
    private void chooseFirstDay() {
        Booking next = BookingLists.nextUpcoming(bookings.getValue(), getNow());
        savedState.set(STATE_BRANCH, next == null
                ? ownBranches.getValue().get(0).getId() : next.record.branchId);
        savedState.set(STATE_DATE, next == null
                ? getNow().toLocalDate() : next.getStart().toLocalDate());
    }
}
