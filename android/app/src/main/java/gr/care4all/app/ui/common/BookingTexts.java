package gr.care4all.app.ui.common;

import android.content.Context;
import android.content.res.ColorStateList;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.StringRes;

import java.time.LocalDateTime;

import gr.care4all.app.R;
import gr.care4all.app.booking.BookingError;
import gr.care4all.app.booking.BookingRules;
import gr.care4all.app.data.local.Booking;
import gr.care4all.app.data.model.BookingStatus;
import gr.care4all.app.review.ReviewError;

/** Τα κείμενα των κανόνων και της κατάστασης, ίδια σε όλες τις οθόνες των κρατήσεων. */
public final class BookingTexts {

    private BookingTexts() {
    }

    /** Οι όροι που βλέπει ο πελάτης πριν από την κράτηση και αποθηκεύονται μαζί της. */
    public static String terms(Context context, int totalCents) {
        return context.getString(R.string.terms,
                Formatters.money(BookingRules.lateFeeCents(totalCents)));
    }

    /** Η ακριβής προθεσμία. Υπολογίζεται κάθε φορά, γιατί αλλάζει μαζί με την ώρα έναρξης. */
    public static String freeUntil(Context context, LocalDateTime start, LocalDateTime now) {
        if (!BookingRules.isFreePeriod(start, now)) {
            return context.getString(R.string.terms_free_passed);
        }
        LocalDateTime limit = BookingRules.freeUntil(start);
        return context.getString(R.string.terms_free_until, context.getString(
                R.string.date_at_time, Formatters.date(limit.toLocalDate()),
                Formatters.time(limit.toLocalTime())));
    }

    @StringRes
    public static int error(BookingError error) {
        switch (error) {
            case SLOT_NOT_AVAILABLE:
                return R.string.error_slot_not_available;
            case START_PASSED:
                return R.string.error_start_passed;
            case TOO_LATE_TO_CHANGE:
                return R.string.error_too_late_to_change;
            case ALREADY_CHANGED:
                return R.string.error_already_changed;
            case TOO_EARLY:
                return R.string.error_too_early;
            case NOT_ARRIVED:
                return R.string.error_not_arrived;
            case NO_CONNECTION:
                return R.string.error_no_connection;
            case SESSION_EXPIRED:
                return R.string.account_error_session_expired;
            case REFUSED:
                return R.string.error_refused;
            case NOT_ACTIVE:
            default:
                return R.string.error_not_active;
        }
    }

    @StringRes
    public static int error(ReviewError error) {
        switch (error) {
            case NOT_YOUR_VISIT:
                return R.string.review_error_not_yours;
            case NOT_COMPLETED:
                return R.string.review_error_not_completed;
            case ALREADY_REVIEWED:
                return R.string.review_error_already_reviewed;
            case NO_CONNECTION:
                return R.string.error_no_connection;
            case SESSION_EXPIRED:
                return R.string.account_error_session_expired;
            case REFUSED:
                return R.string.error_refused;
            case NO_RATING:
            case COMMENT_TOO_LONG:
            case TOO_MANY_PHOTOS:
            default:
                return R.string.review_error_content;
        }
    }

    /** Τι σημαίνουν τα αστέρια, π.χ. 4 -> «Πολύ καλή», ή προτροπή όσο είναι 0. */
    public static String rating(Context context, int stars) {
        return stars == 0 ? context.getString(R.string.review_rating_help)
                : context.getResources().getStringArray(R.array.review_rating_names)[stars - 1];
    }

    /** Ο κωδικός της κράτησης, με σημείωση αν είναι η έτοιμη επίσκεψη επίδειξης. */
    public static String code(Context context, Booking booking) {
        return booking.record.demo
                ? context.getString(R.string.booking_demo_code, booking.getCode())
                : booking.getCode();
    }

    /** Δείχνει την κατάσταση ως έγχρωμη ετικέτα. */
    public static void showStatus(TextView pill, Booking booking, LocalDateTime now) {
        boolean active = booking.getStatus() == BookingStatus.CONFIRMED
                || booking.getStatus() == BookingStatus.ARRIVED;
        boolean waiting = isWaitingForBranch(booking, now);
        @ColorRes int background = active && !waiting ? R.color.success_soft : R.color.neutral_soft;
        @ColorRes int text = active && !waiting ? R.color.success : R.color.text_secondary;
        Context context = pill.getContext();
        pill.setText(waiting ? R.string.status_waiting_branch : labelFor(booking.getStatus()));
        pill.setBackgroundTintList(ColorStateList.valueOf(context.getColor(background)));
        pill.setTextColor(context.getColor(text));
    }

    /** Πέρασε η ώρα, αλλά το κατάστημα δεν έχει δηλώσει ακόμη αν έγινε η επίσκεψη. */
    public static boolean isWaitingForBranch(Booking booking, LocalDateTime now) {
        return booking.getStatus() == BookingStatus.CONFIRMED && !booking.getEnd().isAfter(now);
    }

    @StringRes
    private static int labelFor(BookingStatus status) {
        switch (status) {
            case ARRIVED:
                return R.string.status_arrived;
            case COMPLETED:
                return R.string.status_completed;
            case NO_SHOW:
                return R.string.status_no_show;
            case CANCELLED:
                return R.string.status_cancelled;
            case CONFIRMED:
            default:
                return R.string.status_confirmed;
        }
    }
}
