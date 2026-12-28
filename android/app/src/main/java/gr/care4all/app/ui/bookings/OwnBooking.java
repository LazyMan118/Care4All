package gr.care4all.app.ui.bookings;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.Transformations;

import gr.care4all.app.data.local.Booking;
import gr.care4all.app.data.repository.RepositoryProvider;

/** Δίνει μια κράτηση στις οθόνες μόνο όσο είναι συνδεδεμένος ο πελάτης της. */
final class OwnBooking {

    private OwnBooking() {
    }

    /** Η κράτηση ή null αν ανήκει σε άλλον χρήστη, π.χ. όταν ανοίξει από παλιά ειδοποίηση. */
    static LiveData<Booking> observe(int bookingId) {
        return Transformations.switchMap(
                RepositoryProvider.getSessionRepository().getUserId(),
                userId -> Transformations.map(
                        RepositoryProvider.getBookingRepository().getBooking(bookingId),
                        booking -> belongsTo(booking, userId) ? booking : null));
    }

    private static boolean belongsTo(Booking booking, int userId) {
        return booking != null && booking.record.userId == userId;
    }
}
