package gr.care4all.app.testing;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.IdRes;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.RecyclerView;

import org.robolectric.Robolectric;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.shadows.ShadowDialog;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

import gr.care4all.app.R;

/** Βοηθητικές μέθοδοι για tests που ανοίγουν οθόνες και πατούν κουμπιά με το Robolectric. */
public final class Screens {

    private static final List<ActivityController<?>> OPEN_SCREENS = new ArrayList<>();

    private Screens() {
    }

    public static <T extends Activity> ActivityController<T> open(Class<T> screen, Intent intent) {
        return remember(Robolectric.buildActivity(screen, intent).setup());
    }

    /** Ανοίγει ξανά μια οθόνη με όσα κράτησε το Android όταν έκλεισε την εφαρμογή. */
    public static <T extends Activity> ActivityController<T> reopen(Class<T> screen, Intent intent,
                                                                    Bundle savedState) {
        return remember(Robolectric.buildActivity(screen, intent).setup(savedState));
    }

    private static <T extends Activity> ActivityController<T> remember(
            ActivityController<T> controller) {
        OPEN_SCREENS.add(controller);
        idle();
        return controller;
    }

    /**
     * Κλείνει τις οθόνες του test. Αλλιώς θα έμεναν στη μνήμη και μια αλλαγή θέματος σε επόμενο
     * test θα προσπαθούσε να τις ξαναδημιουργήσει.
     */
    static void closeAll() {
        for (ActivityController<?> controller : OPEN_SCREENS) {
            controller.close();
        }
        OPEN_SCREENS.clear();
    }

    public static <T extends Activity> ActivityController<T> open(Class<T> screen) {
        return open(screen, new Intent(RuntimeEnvironment.getApplication(), screen));
    }

    /** Ανοίγει την οθόνη που μόλις ζήτησε το «from» και ελέγχει ότι είναι η αναμενόμενη. */
    public static <T extends Activity> ActivityController<T> openNext(Activity from,
                                                                      Class<T> expected) {
        return open(expected, nextIntent(from, expected));
    }

    public static Intent nextIntent(Activity from, Class<?> expected) {
        Intent intent = shadowOf(from).getNextStartedActivity();
        assertNotNull("Δεν ζητήθηκε καμία οθόνη", intent);
        assertEquals(expected.getName(), intent.getComponent().getClassName());
        return intent;
    }

    /** Εκτελεί ό,τι περιμένει στο κύριο νήμα. */
    public static void idle() {
        shadowOf(Looper.getMainLooper()).idle();
    }

    /** Περιμένει έως 10 δευτερόλεπτα τη βάση, τις λίστες και τον server: έχουν δικά τους νήματα. */
    public static void waitUntil(BooleanSupplier condition) {
        for (int i = 0; i < 1000; i++) {
            idle();
            if (condition.getAsBoolean()) {
                return;
            }
            try {
                Thread.sleep(10);
            } catch (InterruptedException e) {
                throw new IllegalStateException(e);
            }
        }
        throw new AssertionError("Δεν έγινε αυτό που περίμενε το test");
    }

    public static void waitForText(Activity activity, @IdRes int id, String expected) {
        waitUntil(() -> expected.equals(text(activity, id)));
    }

    public static String text(Activity activity, @IdRes int id) {
        return text(activity.findViewById(id));
    }

    /** Το ειδικό κενό στο «21 €» και στο «3 km» γίνεται κανονικό, για να διαβάζονται τα tests. */
    public static String text(TextView view) {
        return view.getText().toString().replace('\u00A0', ' ');
    }

    /** Αν φαίνεται πράγματι, δηλαδή δεν είναι κρυμμένο ούτε το ίδιο ούτε κάτι που το περιέχει. */
    public static boolean isVisible(Activity activity, @IdRes int id) {
        return activity.findViewById(id).isShown();
    }

    /** Πατά ένα κουμπί όπως ο χρήστης, άρα μόνο αν το κουμπί φαίνεται και είναι ενεργό. */
    public static void click(Activity activity, @IdRes int id) {
        View view = activity.findViewById(id);
        assertTrue("Δεν φαίνεται στην οθόνη", view.isShown());
        assertTrue("Είναι ανενεργό", view.isEnabled());
        view.performClick();
        idle();
    }

    public static int count(Activity activity, @IdRes int listId) {
        RecyclerView list = activity.findViewById(listId);
        return list.getAdapter() == null ? 0 : list.getAdapter().getItemCount();
    }

    /** Η γραμμή μιας λίστας, αφού ζωγραφιστεί. */
    public static View row(Activity activity, @IdRes int listId, int position) {
        RecyclerView list = activity.findViewById(listId);
        waitUntil(() -> list.findViewHolderForAdapterPosition(position) != null);
        return list.findViewHolderForAdapterPosition(position).itemView;
    }

    public static String rowText(Activity activity, @IdRes int listId, int position,
                                 @IdRes int textId) {
        return text(row(activity, listId, position).findViewById(textId));
    }

    /** Πατά μια κατηγορία στη σειρά view_category_chips, με το κείμενο που βλέπει ο χρήστης. */
    public static void clickCategory(Activity activity, String name) {
        ViewGroup chips = activity.findViewById(R.id.categoryChips);
        for (int i = 0; i < chips.getChildCount(); i++) {
            TextView chip = (TextView) chips.getChildAt(i);
            if (name.contentEquals(chip.getText())) {
                chip.performClick();
                idle();
                return;
            }
        }
        throw new AssertionError("Δεν υπάρχει κατηγορία «" + name + "»");
    }

    public static AlertDialog dialog() {
        AlertDialog dialog = (AlertDialog) ShadowDialog.getLatestDialog();
        assertNotNull("Δεν άνοιξε παράθυρο διαλόγου", dialog);
        return dialog;
    }

    /** @param button ένα από τα AlertDialog.BUTTON_POSITIVE και AlertDialog.BUTTON_NEGATIVE */
    public static void clickDialogButton(int button) {
        dialog().getButton(button).performClick();
        idle();
    }
}
