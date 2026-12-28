package gr.care4all.app.notifications;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import java.time.LocalDateTime;

import gr.care4all.app.booking.ReminderRules;
import gr.care4all.app.data.local.Booking;
import gr.care4all.app.data.repository.RepositoryProvider;

/**
 * Η εργασία που εκτελεί το WorkManager όταν έρθει η ώρα μιας υπενθύμισης.
 *
 * Η εφαρμογή μπορεί να είναι κλειστή. Το Android την ξεκινά χωρίς οθόνη, περνά πρώτα από το
 * Care4AllApplication και μετά καλεί την doWork σε νήμα παρασκηνίου.
 */
public class ReminderWorker extends Worker {

    static final String BOOKING_ID = "booking_id";

    public ReminderWorker(@NonNull Context context, @NonNull WorkerParameters parameters) {
        super(context, parameters);
    }

    @NonNull
    @Override
    public Result doWork() {
        Booking booking = RepositoryProvider.getBookingRepository()
                .findBooking(getInputData().getInt(BOOKING_ID, 0));
        int userId = RepositoryProvider.getSessionRepository().getCurrentUserId();
        LocalDateTime now = LocalDateTime.now(RepositoryProvider.getClock());
        if (booking != null && userId == booking.record.userId
                && ReminderRules.isUseful(booking.getStatus(), booking.getStart(), now)) {
            BookingNotifications.showReminder(getApplicationContext(), booking, now);
        }
        return Result.success();
    }
}
