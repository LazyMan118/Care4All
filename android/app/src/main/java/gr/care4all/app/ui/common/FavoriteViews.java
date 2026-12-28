package gr.care4all.app.ui.common;

import android.content.Context;
import android.view.View;
import android.widget.ImageButton;

import com.google.android.material.snackbar.Snackbar;

import gr.care4all.app.R;
import gr.care4all.app.ui.account.SignInActivity;

/** Κοινή εμφάνιση της καρδιάς στα αποτελέσματα, στο κατάστημα και στα αγαπημένα. */
public final class FavoriteViews {

    private static final long PRESS_DURATION = 120;

    private FavoriteViews() {
    }

    /** Το ic_favorite γεμίζει την καρδιά όταν το κουμπί είναι selected. */
    public static void show(ImageButton button, boolean favorite, String branchName) {
        button.setSelected(favorite);
        // Το TalkBack λέει τι θα κάνει το πάτημα και σε ποιο κατάστημα, γιατί η λίστα έχει πολλές.
        button.setContentDescription(button.getContext().getString(
                favorite ? R.string.favorite_remove : R.string.favorite_add, branchName));
    }

    /**
     * Η καρδιά μεγαλώνει για λίγο, ώστε ο χρήστης να δει ότι το πάτημα έπιασε. Αν έχει κλείσει τις
     * κινήσεις στις ρυθμίσεις του κινητού, το Android την αφήνει ακίνητη.
     */
    public static void animatePress(View button) {
        button.animate().scaleX(1.25f).scaleY(1.25f).setDuration(PRESS_DURATION).withEndAction(
                () -> button.animate().scaleX(1f).scaleY(1f).setDuration(PRESS_DURATION));
    }

    /** Ο επισκέπτης βλέπει γιατί δεν αποθηκεύτηκε και πού θα συνδεθεί. */
    public static void showSignInMessage(View anchor) {
        Context context = anchor.getContext();
        Snackbar.make(anchor, R.string.favorite_guest, Snackbar.LENGTH_LONG)
                .setAnchorView(anchor)
                .setAction(R.string.action_sign_in, view ->
                        context.startActivity(SignInActivity.createIntent(context)))
                .show();
    }
}
