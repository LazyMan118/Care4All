package gr.care4all.app.ui.business;

import androidx.annotation.StringRes;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.Transformations;
import androidx.lifecycle.ViewModel;

import java.time.LocalDateTime;
import java.util.List;

import gr.care4all.app.booking.Actor;
import gr.care4all.app.booking.BookingError;
import gr.care4all.app.booking.BookingResult;
import gr.care4all.app.data.local.Booking;
import gr.care4all.app.data.model.BookingStatus;
import gr.care4all.app.data.repository.BookingRepository;
import gr.care4all.app.data.repository.RepositoryProvider;
import gr.care4all.app.ui.common.BookingExtras;

/** Μία κράτηση από την πλευρά του καταστήματος και οι δηλώσεις που μπορεί να κάνει. */
public class BusinessBookingViewModel extends ViewModel {

    private final BookingRepository repository = RepositoryProvider.getBookingRepository();
    private final int bookingId;
    private final LiveData<Booking> booking;
    private final MutableLiveData<Boolean> busy = new MutableLiveData<>(false);
    private final MutableLiveData<Integer> message = new MutableLiveData<>();
    private final MutableLiveData<BookingError> error = new MutableLiveData<>();

    public BusinessBookingViewModel(SavedStateHandle savedState) {
        bookingId = savedState.get(BookingExtras.BOOKING_ID);
        booking = Transformations.switchMap(OwnBranches.observe(), branches ->
                Transformations.map(repository.getBooking(bookingId),
                        found -> belongsTo(found, OwnBranches.idsOf(branches)) ? found : null));
    }

    private static boolean belongsTo(Booking booking, List<Integer> branchIds) {
        return booking != null && branchIds.contains(booking.record.branchId);
    }

    LiveData<Booking> getBooking() {
        return booking;
    }

    /** true από κάθε δήλωση μέχρι την απάντηση. */
    LiveData<Boolean> isBusy() {
        return busy;
    }

    /** Τι έγινε με την τελευταία δήλωση, ως αναγνωριστικό κειμένου, ή null. */
    LiveData<Integer> getMessage() {
        return message;
    }

    void clearMessage() {
        message.setValue(null);
    }

    /** Γιατί δεν έγινε η τελευταία δήλωση ή null. */
    LiveData<BookingError> getError() {
        return error;
    }

    void clearError() {
        error.setValue(null);
    }

    LocalDateTime getNow() {
        return LocalDateTime.now(RepositoryProvider.getClock());
    }

    void changeStatus(BookingStatus newStatus, @StringRes int successMessage) {
        busy.setValue(true);
        repository.changeStatus(bookingId, newStatus, result -> show(result, successMessage));
    }

    void cancel(@StringRes int successMessage) {
        busy.setValue(true);
        repository.cancel(bookingId, Actor.BRANCH, result -> show(result, successMessage));
    }

    private void show(BookingResult result, @StringRes int successMessage) {
        busy.setValue(false);
        if (result.isSuccess()) {
            message.setValue(successMessage);
        } else {
            error.setValue(result.getError());
        }
    }
}
