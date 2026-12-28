package gr.care4all.app.ui.common;

import androidx.annotation.DrawableRes;

import java.util.HashMap;
import java.util.Map;

import gr.care4all.app.R;
import gr.care4all.app.data.model.Service;
import gr.care4all.app.data.model.ServiceIds;

/**
 * Το εικονίδιο κάθε υπηρεσίας. Ο κατάλογος έχει μόνο δεδομένα, γι' αυτό η αντιστοίχιση του κωδικού
 * της υπηρεσίας με ένα σχέδιο γίνεται εδώ, στο κομμάτι της οθόνης.
 */
public final class ServiceIcons {

    private static final Map<Integer, Integer> ICONS = new HashMap<>();

    static {
        // Κουρείο
        ICONS.put(ServiceIds.MENS_HAIRCUT, R.drawable.ic_scissors);
        ICONS.put(ServiceIds.BEARD_CARE, R.drawable.ic_beard);
        ICONS.put(ServiceIds.TRADITIONAL_SHAVE, R.drawable.ic_razor);
        ICONS.put(12, R.drawable.ic_baby);              // Παιδικό κούρεμα
        ICONS.put(13, R.drawable.ic_clipper);           // Κούρεμα με μηχανή
        ICONS.put(14, R.drawable.ic_comb);              // Κούρεμα fade

        // Μαλλιά
        ICONS.put(ServiceIds.HAIR_WASH, R.drawable.ic_droplets);
        ICONS.put(ServiceIds.WOMENS_HAIRCUT, R.drawable.ic_scissors);
        ICONS.put(ServiceIds.BLOW_DRY, R.drawable.ic_hair_dryer);
        ICONS.put(ServiceIds.HAIR_COLOR, R.drawable.ic_tint_brush);
        ICONS.put(15, R.drawable.ic_palette);           // Βαφή σε όλο το μήκος
        ICONS.put(16, R.drawable.ic_sparkles);          // Ανταύγειες
        ICONS.put(17, R.drawable.ic_paintbrush);        // Balayage
        ICONS.put(18, R.drawable.ic_straight_hair);     // Θεραπεία κερατίνης
        ICONS.put(19, R.drawable.ic_mask_jar);          // Μάσκα ενυδάτωσης μαλλιών
        ICONS.put(20, R.drawable.ic_crown);             // Νυφικό χτένισμα
        ICONS.put(21, R.drawable.ic_braid);             // Πλεξούδες

        // Νύχια
        ICONS.put(ServiceIds.MANICURE, R.drawable.ic_hand);
        ICONS.put(ServiceIds.PEDICURE, R.drawable.ic_foot);
        ICONS.put(22, R.drawable.ic_nail_polish);       // Ημιμόνιμο μανικιούρ
        ICONS.put(23, R.drawable.ic_foot_polish);       // Ημιμόνιμο πεντικιούρ
        ICONS.put(24, R.drawable.ic_nail);              // Τεχνητά νύχια με τζελ
        ICONS.put(25, R.drawable.ic_brush);             // Nail art
        ICONS.put(26, R.drawable.ic_eraser);            // Αφαίρεση ημιμόνιμου
        ICONS.put(27, R.drawable.ic_bubbles);           // Spa πεντικιούρ

        // Αισθητική
        ICONS.put(ServiceIds.FACIAL_CLEANSING, R.drawable.ic_soap);
        ICONS.put(28, R.drawable.ic_droplet);           // Ενυδάτωση προσώπου
        ICONS.put(29, R.drawable.ic_flower);            // Αντιγηραντική περιποίηση
        ICONS.put(30, R.drawable.ic_layers);            // Ήπιο peeling

        // Φρύδια και βλεφαρίδες
        ICONS.put(ServiceIds.EYEBROWS, R.drawable.ic_brow_care);
        ICONS.put(31, R.drawable.ic_thread);            // Φρύδια με κλωστή
        ICONS.put(32, R.drawable.ic_pipette);           // Βαφή φρυδιών
        ICONS.put(33, R.drawable.ic_brow_hairs);        // Lamination φρυδιών
        ICONS.put(34, R.drawable.ic_lash_lift);         // Lifting βλεφαρίδων
        ICONS.put(35, R.drawable.ic_lashes);            // Extensions βλεφαρίδων

        // Μακιγιάζ
        ICONS.put(42, R.drawable.ic_sun);               // Ημέρας
        ICONS.put(43, R.drawable.ic_moon);              // Βραδινό
        ICONS.put(44, R.drawable.ic_crown);             // Νυφικό
        ICONS.put(45, R.drawable.ic_graduation);        // Μάθημα μακιγιάζ
        ICONS.put(46, R.drawable.ic_carnival_mask);     // Αποκριάτικο

        // Μασάζ και σώμα
        ICONS.put(47, R.drawable.ic_massage);           // Χαλαρωτικό μασάζ
        ICONS.put(48, R.drawable.ic_hand_grab);         // Μασάζ βαθιών ιστών
        ICONS.put(49, R.drawable.ic_spine);             // Μασάζ πλάτης και αυχένα
        ICONS.put(50, R.drawable.ic_hot_stones);        // Μασάζ με ζεστές πέτρες
        ICONS.put(51, R.drawable.ic_shell);             // Απολέπιση σώματος
        ICONS.put(52, R.drawable.ic_bath);              // Χαμάμ

        // Τρυπήματα
        ICONS.put(55, R.drawable.ic_ear);               // Τρύπημα αυτιού
        ICONS.put(56, R.drawable.ic_gem);               // Τρύπημα μύτης
    }

    private ServiceIcons() {
    }

    /**
     * Η αποτρίχωση και τα τατουάζ κρατούν το εικονίδιο της κατηγορίας τους, γιατί αλλάζει μόνο το
     * σημείο του σώματος ή η διάρκεια. Το ίδιο ισχύει για υπηρεσία που θα προστεθεί αργότερα.
     */
    @DrawableRes
    public static int forService(Service service) {
        Integer icon = ICONS.get(service.getId());
        if (icon != null) {
            return icon;
        }
        return CategoryInfo.of(service.getCategories().iterator().next()).icon;
    }
}
