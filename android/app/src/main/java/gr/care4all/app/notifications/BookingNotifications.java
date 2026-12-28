package gr.care4all.app.notifications;

import android.Manifest;
import android.app.Notification;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.activity.result.ActivityResultLauncher;
import androidx.annotation.DrawableRes;
import androidx.annotation.StringRes;
import androidx.core.app.NotificationChannelCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.app.TaskStackBuilder;
import androidx.core.content.ContextCompat;

import java.time.LocalDateTime;
import java.util.Arrays;

import gr.care4all.app.R;
import gr.care4all.app.booking.BookingRules;
import gr.care4all.app.data.local.Booking;
import gr.care4all.app.ui.bookings.BookingDetailsActivity;
import gr.care4all.app.ui.bookings.BookingsActivity;
import gr.care4all.app.ui.common.BookingTexts;
import gr.care4all.app.ui.common.Formatters;
import gr.care4all.app.ui.home.HomeActivity;

/** Οι ειδοποιήσεις των κρατήσεων. Το πάτημα κάθε μίας ανοίγει τη δική της κράτηση. */
public final class BookingNotifications {

    private static final String CHANNEL_BOOKINGS = "bookings";
    private static final String CHANNEL_REMINDERS = "reminders";

    private BookingNotifications() {
    }

    /** Ένα κανάλι για κάθε είδος. Στις ρυθμίσεις του Android ο χρήστης τα κλείνει χωριστά. */
    public static void createChannels(Context context) {
        NotificationManagerCompat.from(context).createNotificationChannelsCompat(Arrays.asList(
                new NotificationChannelCompat.Builder(CHANNEL_BOOKINGS,
                        NotificationManagerCompat.IMPORTANCE_DEFAULT)
                        .setName(context.getString(R.string.channel_bookings))
                        .setDescription(context.getString(R.string.channel_bookings_detail))
                        .build(),
                new NotificationChannelCompat.Builder(CHANNEL_REMINDERS,
                        NotificationManagerCompat.IMPORTANCE_HIGH)
                        .setName(context.getString(R.string.channel_reminders))
                        .setDescription(context.getString(R.string.channel_reminders_detail))
                        .build()));
    }

    /**
     * Από το Android 13 ο χρήστης πρέπει να δώσει άδεια. Στα παλαιότερα επιτρέπονται, εκτός αν τις
     * έχει κλείσει από τις ρυθμίσεις.
     */
    public static boolean checkPermission(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return NotificationManagerCompat.from(context).areNotificationsEnabled();
        }
        return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
    }

    /** Ανοίγει το παράθυρο του Android για την άδεια. Η απάντηση έρχεται στο launcher. */
    public static void askForPermission(ActivityResultLauncher<String> launcher) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }

    // ----- Οι δύο περιπτώσεις -----

    /** Αμέσως μετά την κράτηση ή την αλλαγή ώρας. */
    public static void showConfirmation(Context context, Booking booking, boolean timeChanged) {
        show(context, booking, CHANNEL_BOOKINGS, R.drawable.ic_calendar_check,
                timeChanged ? R.string.confirmation_changed_title : R.string.confirmation_title,
                describe(context, booking));
    }

    /** Λίγες ώρες πριν από την επίσκεψη. Καλείται από το ReminderWorker. */
    static void showReminder(Context context, Booking booking, LocalDateTime now) {
        String text = describe(context, booking);
        if (BookingRules.isFreePeriod(booking.getStart(), now)) {
            text += "\n" + BookingTexts.freeUntil(context, booking.getStart(), now);
        }
        show(context, booking, CHANNEL_REMINDERS, R.drawable.ic_bell,
                R.string.notification_reminder, text);
    }

    /** «Τρίτη 29 Δεκ στις 17:30 · Σκάλα Barber» */
    private static String describe(Context context, Booking booking) {
        return context.getString(R.string.text_with_dot,
                context.getString(R.string.date_at_time,
                        Formatters.date(booking.getStart().toLocalDate()),
                        Formatters.time(booking.getStart().toLocalTime())),
                booking.branch.name);
    }

    private static void show(Context context, Booking booking, String channel,
                             @DrawableRes int icon, @StringRes int title, String text) {
        if (!checkPermission(context)) {
            return;
        }
        Notification notification = new NotificationCompat.Builder(context, channel)
                .setSmallIcon(icon)
                .setColor(context.getColor(R.color.primary))
                .setContentTitle(context.getString(title))
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(openBooking(context, booking.getId()))
                .setAutoCancel(true)
                .build();
        // Ίδιο id για την ίδια κράτηση: η υπενθύμιση παίρνει τη θέση της επιβεβαίωσης.
        NotificationManagerCompat.from(context).notify(booking.getId(), notification);
    }

    /**
     * Τι θα ανοίξει το πάτημα. Κάτω από τα στοιχεία της κράτησης μπαίνουν οι κρατήσεις και η
     * αρχική, ώστε το Back να οδηγεί εκεί και όχι έξω από την εφαρμογή.
     */
    private static PendingIntent openBooking(Context context, int bookingId) {
        return TaskStackBuilder.create(context)
                .addNextIntent(HomeActivity.createIntent(context))
                .addNextIntent(new Intent(context, BookingsActivity.class))
                .addNextIntent(BookingDetailsActivity.createIntent(context, bookingId))
                // Διαφορετικό requestCode ανά κράτηση. Αλλιώς το Android θα έδινε σε όλες τις
                // ειδοποιήσεις το ίδιο PendingIntent, δηλαδή την ίδια κράτηση.
                .getPendingIntent(bookingId,
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static void remove(Context context, int bookingId) {
        NotificationManagerCompat.from(context).cancel(bookingId);
    }

    static void removeAll(Context context) {
        NotificationManagerCompat.from(context).cancelAll();
    }
}
