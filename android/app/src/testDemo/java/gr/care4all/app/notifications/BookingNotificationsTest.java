package gr.care4all.app.notifications;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;
import static gr.care4all.app.testing.Screens.idle;
import static gr.care4all.app.testing.Screens.open;
import static gr.care4all.app.testing.Screens.waitForText;
import static gr.care4all.app.testing.Screens.waitUntil;
import static gr.care4all.app.testing.TestBranches.TUESDAY;

import android.Manifest;
import android.app.Application;
import android.app.Notification;
import android.app.NotificationManager;
import android.content.Intent;

import androidx.work.WorkInfo;
import androidx.work.WorkManager;
import androidx.work.testing.WorkManagerTestInitHelper;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;

import gr.care4all.app.R;
import gr.care4all.app.booking.Actor;
import gr.care4all.app.data.model.User;
import gr.care4all.app.data.repository.DemoUsers;
import gr.care4all.app.data.repository.RepositoryProvider;
import gr.care4all.app.testing.TestApplication;
import gr.care4all.app.testing.TestBookings;
import gr.care4all.app.testing.TestUsers;
import gr.care4all.app.ui.bookings.BookingConfirmationActivity;
import gr.care4all.app.ui.bookings.BookingDetailsActivity;
import gr.care4all.app.ui.common.BookingExtras;
import gr.care4all.app.ui.profile.ProfileActivity;

/** Οι δύο περιπτώσεις ειδοποιήσεων και η άδειά τους (Robolectric, όχι κινητό). */
@RunWith(RobolectricTestRunner.class)
public class BookingNotificationsTest {

    private static final User ARIS = DemoUsers.ARIS;
    private static final User MARIA = DemoUsers.MARIA;

    private final Application application = RuntimeEnvironment.getApplication();

    // ----- Επιβεβαίωση -----

    @Test
    public void confirmation_isSentOnceAndOpensItsBooking() {
        allowNotifications();
        int first = TestBookings.book(ARIS, "17:30");
        int second = TestBookings.book(ARIS, "18:05");
        ActivityController<BookingConfirmationActivity> confirmation = openConfirmation(first);
        waitUntil(() -> notifications().size() == 1);
        openConfirmation(second);
        waitUntil(() -> notifications().size() == 2);

        confirmation.recreate();
        idle();
        assertEquals("Η περιστροφή δεν στέλνει κι άλλη", 2, notifications().size());

        Notification sent = shadowOf(manager()).getNotification(first);
        assertEquals("Το ραντεβού κλείστηκε!", shadowOf(sent).getContentTitle());
        assertEquals("Τρίτη 29 Δεκ στις 17:30 · Σκάλα Barber", shadowOf(sent).getContentText());
        assertEquals(first, bookingOpenedBy(sent));
        assertEquals(second, bookingOpenedBy(shadowOf(manager()).getNotification(second)));
    }

    @Test
    public void deniedPermission_keepsBookingWithoutNotification() {
        BookingConfirmationActivity confirmation =
                openConfirmation(TestBookings.book(ARIS, "17:30")).get();
        String[] asked = shadowOf(confirmation).getLastRequestedPermission().requestedPermissions;
        assertEquals(Manifest.permission.POST_NOTIFICATIONS, asked[0]);

        waitForText(confirmation, R.id.nameText, "Σκάλα Barber");
        assertTrue(notifications().isEmpty());
    }

    @Test
    public void notificationOfOtherUser_doesNotShowBooking() {
        int bookingId = TestBookings.book(ARIS, "17:30");
        TestUsers.signIn(MARIA);
        BookingDetailsActivity details = open(BookingDetailsActivity.class,
                BookingDetailsActivity.createIntent(application, bookingId)).get();
        waitUntil(details::isFinishing);
    }

    // ----- Υπενθύμιση -----

    @Test
    public void reminder_followsTheBooking() {
        int bookingId = TestBookings.book(ARIS, "17:30");
        // Από Κυριακή 10:00 έως Τρίτη 14:30, τρεις ώρες πριν από το ραντεβού.
        waitUntil(() -> hasReminderIn(bookingId, Duration.ofHours(52).plusMinutes(30)));

        TestBookings.changeTime(bookingId, "18:05");
        waitUntil(() -> hasReminderIn(bookingId, Duration.ofHours(53).plusMinutes(5)));

        TestBookings.cancel(bookingId, Actor.CUSTOMER);
        waitUntil(() -> pendingReminders(bookingId).isEmpty());
    }

    @Test
    public void reminder_isShownThreeHoursBefore() {
        allowNotifications();
        int bookingId = TestBookings.book(ARIS, "17:30");
        waitUntil(() -> pendingReminders(bookingId).size() == 1);

        TestApplication.getClock().set(TUESDAY.atTime(14, 40));
        runReminder(bookingId);

        Notification reminder = shadowOf(manager()).getNotification(bookingId);
        assertEquals("Το ραντεβού σου πλησιάζει", shadowOf(reminder).getContentTitle());
        assertEquals("Τρίτη 29 Δεκ στις 17:30 · Σκάλα Barber\nΔωρεάν έως Τρίτη 29 Δεκ στις 15:30.",
                shadowOf(reminder).getContentText());
        assertEquals(bookingId, bookingOpenedBy(reminder));
    }

    @Test
    public void lateReminder_isSkippedAfterStart() {
        allowNotifications();
        int bookingId = TestBookings.book(ARIS, "17:30");
        waitUntil(() -> pendingReminders(bookingId).size() == 1);

        TestApplication.getClock().set(TUESDAY.atTime(17, 30));
        runReminder(bookingId);
        assertTrue(notifications().isEmpty());
    }

    @Test
    public void signOutAndSwitch_removeReminders() {
        allowNotifications();
        int bookingId = TestBookings.book(ARIS, "17:30");
        openConfirmation(bookingId);
        waitUntil(() -> pendingReminders(bookingId).size() == 1 && notifications().size() == 1);

        ProfileActivity profile = open(ProfileActivity.class).get();
        profile.findViewById(R.id.remindersSwitch).performClick();
        waitUntil(() -> pendingReminders(bookingId).isEmpty());
        profile.findViewById(R.id.remindersSwitch).performClick();
        waitUntil(() -> pendingReminders(bookingId).size() == 1);

        RepositoryProvider.getAccountRepository().signOut();
        waitUntil(() -> pendingReminders(bookingId).isEmpty());
        assertTrue("Ο επόμενος χρήστης δεν βλέπει τις ειδοποιήσεις", notifications().isEmpty());
    }

    @Test
    public void switchWithoutPermission_explainsAndAsks() {
        ProfileActivity profile = open(ProfileActivity.class).get();
        waitForText(profile, R.id.remindersDetail,
                "Το Android δεν επιτρέπει ειδοποιήσεις από την εφαρμογή.");
        profile.findViewById(R.id.remindersSwitch).performClick();
        waitForText(profile, R.id.remindersDetail,
                "Ειδοποίηση περίπου 3 ώρες πριν. Το Android μπορεί να την εμφανίσει λίγο αργότερα.");
        assertFalse(RepositoryProvider.getSettingsRepository().areRemindersEnabled());

        profile.findViewById(R.id.remindersSwitch).performClick();
        assertEquals(Manifest.permission.POST_NOTIFICATIONS,
                shadowOf(profile).getLastRequestedPermission().requestedPermissions[0]);
    }

    // ----- Βοηθητικές μέθοδοι -----

    private void allowNotifications() {
        shadowOf(application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS);
    }

    private ActivityController<BookingConfirmationActivity> openConfirmation(int bookingId) {
        return open(BookingConfirmationActivity.class,
                new Intent().putExtra(BookingExtras.BOOKING_ID, bookingId));
    }

    private NotificationManager manager() {
        return application.getSystemService(NotificationManager.class);
    }

    private List<Notification> notifications() {
        return shadowOf(manager()).getAllNotifications();
    }

    /** Το id της κράτησης που θα άνοιγε το πάτημα της ειδοποίησης. */
    private static int bookingOpenedBy(Notification notification) {
        Intent[] screens = shadowOf(notification.contentIntent).getSavedIntents();
        Intent last = screens[screens.length - 1];
        assertEquals(BookingDetailsActivity.class.getName(), last.getComponent().getClassName());
        return last.getIntExtra(BookingExtras.BOOKING_ID, 0);
    }

    private List<WorkInfo> pendingReminders(int bookingId) {
        List<WorkInfo> pending = new ArrayList<>();
        try {
            for (WorkInfo work : WorkManager.getInstance(application).getWorkInfosForUniqueWork(
                    ReminderScheduler.workName(bookingId)).get()) {
                if (!work.getState().isFinished()) {
                    pending.add(work);
                }
            }
        } catch (ExecutionException | InterruptedException e) {
            throw new IllegalStateException(e);
        }
        return pending;
    }

    private boolean hasReminderIn(int bookingId, Duration delay) {
        List<WorkInfo> pending = pendingReminders(bookingId);
        return pending.size() == 1
                && pending.get(0).getInitialDelayMillis() == delay.toMillis();
    }

    /** Λέει στο WorkManager των tests ότι πέρασε ο χρόνος αναμονής. */
    private void runReminder(int bookingId) {
        WorkManagerTestInitHelper.getTestDriver(application)
                .setInitialDelayMet(pendingReminders(bookingId).get(0).getId());
        waitUntil(() -> pendingReminders(bookingId).isEmpty());
    }
}
