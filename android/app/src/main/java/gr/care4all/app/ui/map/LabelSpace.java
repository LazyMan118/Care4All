package gr.care4all.app.ui.map;

import android.graphics.Rect;

import java.util.ArrayList;
import java.util.List;

/**
 * Μοιράζει τον χώρο του χάρτη στις ετικέτες των καταστημάτων. Στο κέντρο της πόλης τα καταστήματα
 * είναι δίπλα δίπλα και οι ετικέτες τους θα έπεφταν η μία πάνω στην άλλη.
 */
final class LabelSpace {

    private final List<Rect> taken = new ArrayList<>();

    /** Αν η θέση είναι ελεύθερη την κρατά. Όποιος ρωτήσει πρώτος έχει προτεραιότητα. */
    boolean take(Rect label) {
        for (Rect other : taken) {
            if (Rect.intersects(other, label)) {
                return false;
            }
        }
        taken.add(label);
        return true;
    }
}
