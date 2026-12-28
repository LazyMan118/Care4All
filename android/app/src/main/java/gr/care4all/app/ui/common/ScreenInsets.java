package gr.care4all.app.ui.common;

import android.view.View;
import android.view.ViewGroup;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/**
 * Από το Android 15 η εφαρμογή σχεδιάζεται και πίσω από τις μπάρες του συστήματος (edge-to-edge).
 * Εδώ προσθέτουμε τόσο κενό όσο πιάνουν, ώστε να μην κρύβεται το περιεχόμενο.
 */
public final class ScreenInsets {

    private ScreenInsets() {
    }

    /**
     * @param root      η ρίζα του layout: κενό πάνω και στα πλάγια
     * @param bottomBar η κάτω περιοχή ενεργειών ή null αν η οθόνη έχει BottomNavigationView,
     *                  που φροντίζει μόνο του το κάτω κενό
     */
    public static void apply(View root, View bottomBar) {
        int originalBottomPadding = bottomBar == null ? 0 : bottomBar.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            view.setPadding(bars.left, bars.top, bars.right, 0);
            if (bottomBar != null) {
                Insets keyboard = windowInsets.getInsets(WindowInsetsCompat.Type.ime());
                bottomBar.setPadding(bottomBar.getPaddingLeft(), bottomBar.getPaddingTop(),
                        bottomBar.getPaddingRight(),
                        originalBottomPadding + Math.max(bars.bottom, keyboard.bottom));
            }
            return windowInsets;
        });
    }

    /** Το φόντο του πλαϊνού μενού φτάνει ως πάνω. Κατεβαίνουν μόνο τα στοιχεία της κεφαλίδας. */
    public static void applyToDrawer(View drawer, View header) {
        int originalTopPadding = header.getPaddingTop();
        ViewCompat.setOnApplyWindowInsetsListener(header, (view, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            view.setPadding(view.getPaddingLeft(), originalTopPadding + bars.top,
                    view.getPaddingRight(), view.getPaddingBottom());
            drawer.setPadding(bars.left, 0, 0, 0);
            return windowInsets;
        });
    }

    /**
     * Για οθόνη με φωτογραφία στην κορυφή: η φωτογραφία φτάνει ως πάνω, πίσω από την ώρα και την
     * μπαταρία, και κατεβαίνει μόνο η γραμμή με τα κουμπιά.
     */
    public static void applyBehindPhoto(View root, View toolbar, View bottomBar) {
        int originalBottomPadding = bottomBar.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            view.setPadding(bars.left, 0, bars.right, 0);
            ViewGroup.MarginLayoutParams params =
                    (ViewGroup.MarginLayoutParams) toolbar.getLayoutParams();
            params.topMargin = bars.top;
            toolbar.setLayoutParams(params);
            bottomBar.setPadding(bottomBar.getPaddingLeft(), bottomBar.getPaddingTop(),
                    bottomBar.getPaddingRight(), originalBottomPadding + bars.bottom);
            return windowInsets;
        });
    }
}
