package gr.care4all.app.ui.bookings;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.Transformations;
import androidx.lifecycle.ViewModel;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import gr.care4all.app.booking.BookingGroup;
import gr.care4all.app.booking.BookingLists;
import gr.care4all.app.data.local.Booking;
import gr.care4all.app.data.model.Service;
import gr.care4all.app.data.repository.RepositoryProvider;
import gr.care4all.app.data.repository.SessionRepository;
import gr.care4all.app.search.SearchCriteria;
import gr.care4all.app.ui.common.DefaultSearch;

/** Οι κρατήσεις του συνδεδεμένου χρήστη, χωρισμένες στις καρτέλες της C12. */
public class BookingsViewModel extends ViewModel {

    private static final String STATE_GROUP = "group";

    private final LiveData<Integer> userId =
            RepositoryProvider.getSessionRepository().getUserId();
    private final LiveData<List<Booking>> allBookings;
    private final MutableLiveData<BookingGroup> group;
    private final MediatorLiveData<List<Booking>> visibleBookings = new MediatorLiveData<>();

    public BookingsViewModel(SavedStateHandle savedState) {
        group = savedState.getLiveData(STATE_GROUP, BookingGroup.UPCOMING);
        // switchMap: όταν αλλάξει ο χρήστης, παύουμε να βλέπουμε τις κρατήσεις του προηγούμενου.
        allBookings = Transformations.switchMap(userId, id -> id == SessionRepository.GUEST
                ? new MutableLiveData<>(Collections.emptyList())
                : RepositoryProvider.getBookingRepository().getBookings(id));
        visibleBookings.addSource(allBookings, value -> update());
        visibleBookings.addSource(group, value -> update());
    }

    LiveData<Integer> getUserId() {
        return userId;
    }

    boolean isGuest() {
        return !RepositoryProvider.getSessionRepository().isSignedIn();
    }

    LiveData<List<Service>> getServices() {
        return RepositoryProvider.getBranchRepository().getServices();
    }

    LiveData<BookingGroup> getGroup() {
        return group;
    }

    LiveData<List<Booking>> getVisibleBookings() {
        return visibleBookings;
    }

    void showGroup(BookingGroup newGroup) {
        group.setValue(newGroup);
    }

    LocalDateTime getNow() {
        return LocalDateTime.now(RepositoryProvider.getClock());
    }

    /** Νέα αναζήτηση με τις υπηρεσίες μιας παλιάς κράτησης, σε σημερινές τιμές και ώρες. */
    SearchCriteria createRepeatCriteria(Booking booking) {
        return DefaultSearch.create().withServiceIds(booking.getServiceIds());
    }

    /** Καλείται και όταν η οθόνη ξαναφαίνεται, γιατί στο μεταξύ μπορεί να πέρασε η ώρα κάποιας. */
    void update() {
        if (allBookings.getValue() != null) {
            visibleBookings.setValue(BookingLists.inGroup(
                    allBookings.getValue(), group.getValue(), getNow()));
        }
    }
}
