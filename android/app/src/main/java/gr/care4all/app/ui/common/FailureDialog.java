package gr.care4all.app.ui.common;

import android.content.Context;

import androidx.annotation.StringRes;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import gr.care4all.app.R;
import gr.care4all.app.booking.BookingError;
import gr.care4all.app.data.Diagnostics;
import gr.care4all.app.review.ReviewError;

/**
 * Εξηγεί γιατί δεν έγινε μια σημαντική ενέργεια και τι μπορεί να κάνει ο χρήστης. Ένα Snackbar
 * φεύγει μόνο του μετά από λίγο. Αυτό μένει μέχρι να διαβαστεί.
 */
public final class FailureDialog {

    private FailureDialog() {
    }

    /**
     * Για κράτηση, αλλαγή, ακύρωση ή δήλωση. Όταν ο server δεν απάντησε δεν λέμε «δεν έγινε», γιατί
     * μπορεί να έγινε και να χάθηκε μόνο η απάντηση.
     *
     * @param afterwards τι γίνεται όταν κλείσει, με όποιον τρόπο κι αν κλείσει
     */
    public static void show(Context context, BookingError error, @StringRes int failedTitle,
                            @StringRes int unconfirmedTitle, Runnable afterwards) {
        report(context, error);
        if (error != BookingError.SESSION_EXPIRED) {
            show(context, error == BookingError.NO_CONNECTION ? unconfirmedTitle : failedTitle,
                    BookingTexts.error(error), afterwards);
        }
        // Τη λήξη της σύνδεσης την ανακοινώνει η ίδια η αποσύνδεση, σε όποια οθόνη κι αν συμβεί.
    }

    public static void show(Context context, BookingError error, @StringRes int failedTitle,
                            @StringRes int unconfirmedTitle) {
        show(context, error, failedTitle, unconfirmedTitle, () -> { });
    }

    public static void show(Context context, ReviewError error) {
        report(context, error);
        if (error != ReviewError.SESSION_EXPIRED) {
            show(context, error == ReviewError.NO_CONNECTION
                            ? R.string.review_not_confirmed : R.string.review_failed,
                    BookingTexts.error(error), () -> { });
        }
    }

    /** Σε ποια οθόνη και για ποιον λόγο. Ο κανόνας βρίσκεται ψάχνοντας τη λέξη στον κώδικα. */
    private static void report(Context context, Enum<?> error) {
        Diagnostics.report(context.getClass().getSimpleName(), error.name());
    }

    private static void show(Context context, @StringRes int title, @StringRes int message,
                             Runnable afterwards) {
        new MaterialAlertDialogBuilder(context)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(R.string.action_ok, null)
                .setOnDismissListener(dialog -> afterwards.run())
                .show();
    }
}
