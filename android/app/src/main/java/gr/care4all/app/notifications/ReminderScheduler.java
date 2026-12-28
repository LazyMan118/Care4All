package gr.care4all.app.notifications;

import android.content.Context;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;
import androidx.work.Data;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import gr.care4all.app.booking.ReminderRules;
import gr.care4all.app.data.local.Booking;
import gr.care4all.app.data.model.BookingStatus;
import gr.care4all.app.data.model.GreekTime;
import gr.care4all.app.data.repository.BookingRepository;
import gr.care4all.app.data.repository.SessionRepository;
import gr.care4all.app.data.repository.SettingsRepository;

/**
 * Κρατά προγραμματισμένη μία υπενθύμιση για κάθε επόμενη κράτηση του συνδεδεμένου χρήστη.
 *
 * Παρακολουθεί τις κρατήσεις στη Room. Έτσι, μετά από κράτηση, αλλαγή ώρας ή ακύρωση, καμία οθόνη
 * δεν χρειάζεται να θυμηθεί την υπενθύμιση. Το WorkManager την κρατά και μετά από επανεκκίνηση του
 * κινητού, αλλά δεν υπόσχεται ακριβή ώρα: για οικονομία μπαταρίας το Android μπορεί να την
 * καθυστερήσει.
 */
public class ReminderScheduler {

    private static final String TAG = "reminder";

    private final Context context;
    private final Clock clock;
    private final SessionRepository session;
    private final SettingsRepository settings;
    private final BookingRepository bookingRepository;
    private int knownUserId;
    private List<Booking> bookings = Collections.emptyList();

    public ReminderScheduler(Context context, Clock clock, SessionRepository session,
                             SettingsRepository settings, BookingRepository bookingRepository) {
        this.context = context;
        this.clock = clock;
        this.session = session;
        this.settings = settings;
        this.bookingRepository = bookingRepository;
    }

    /** Καλείται μία φορά στην εκκίνηση. Το observeForever ισχύει όσο ζει η εφαρμογή. */
    public void start() {
        knownUserId = session.getCurrentUserId();
        session.getUserId().observeForever(this::onUserChanged);
        LiveData<List<Booking>> userBookings = Transformations.switchMap(session.getUserId(),
                id -> id == SessionRepository.GUEST
                        ? new MutableLiveData<>(Collections.emptyList())
                        : bookingRepository.getBookings(id));
        userBookings.observeForever(newBookings -> {
            bookings = newBookings;
            update();
        });
        settings.getRemindersEnabled().observeForever(enabled -> update());
    }

    /** Ο επόμενος χρήστης του κινητού δεν πρέπει να δει ειδοποιήσεις του προηγούμενου. */
    private void onUserChanged(int userId) {
        if (userId != knownUserId) {
            knownUserId = userId;
            WorkManager.getInstance(context).cancelAllWorkByTag(TAG);
            BookingNotifications.removeAll(context);
        }
    }

    private void update() {
        if (!settings.areRemindersEnabled()) {
            WorkManager.getInstance(context).cancelAllWorkByTag(TAG);
            return;
        }
        LocalDateTime now = LocalDateTime.now(clock);
        for (Booking booking : bookings) {
            LocalDateTime reminderTime = ReminderRules.timeFor(booking.getStart());
            if (!booking.getStart().isAfter(now)) {
                continue;
            }
            if (booking.getStatus() != BookingStatus.CONFIRMED) {
                WorkManager.getInstance(context).cancelUniqueWork(workName(booking.getId()));
                BookingNotifications.remove(context, booking.getId());
            } else if (reminderTime.isAfter(now)) {
                schedule(booking.getId(), now, reminderTime);
            }
            // Αλλιώς η ώρα της πέρασε. Ή έχει ήδη φανεί ή την έχει στη σειρά του το Android.
        }
    }

    /** REPLACE: αν η ώρα του ραντεβού άλλαξε, η παλιά υπενθύμιση φεύγει. */
    private void schedule(int bookingId, LocalDateTime now, LocalDateTime reminderTime) {
        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(ReminderWorker.class)
                .setInitialDelay(Duration.between(
                        now.atZone(GreekTime.ZONE), reminderTime.atZone(GreekTime.ZONE)))
                .setInputData(new Data.Builder()
                        .putInt(ReminderWorker.BOOKING_ID, bookingId).build())
                .addTag(TAG)
                .build();
        WorkManager.getInstance(context).enqueueUniqueWork(
                workName(bookingId), ExistingWorkPolicy.REPLACE, request);
    }

    /** Ένα όνομα ανά κράτηση, άρα ποτέ δύο υπενθυμίσεις για το ίδιο ραντεβού. */
    static String workName(int bookingId) {
        return TAG + "-" + bookingId;
    }
}
