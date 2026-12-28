package gr.care4all.app.data.local;

import androidx.room.TypeConverter;

import org.json.JSONException;
import org.json.JSONObject;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import gr.care4all.app.catalog.CatalogJson;
import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.GreekTime;
import gr.care4all.app.data.model.Service;

/**
 * Τύποι που δεν έχει η SQLite. Η Room καλεί αυτές τις μεθόδους σε κάθε εγγραφή και ανάγνωση, στο
 * νήμα της βάσης.
 */
public final class Converters {

    private Converters() {
    }

    // ----- Ημερομηνίες -----

    @TypeConverter
    public static Long toMillis(LocalDateTime time) {
        return time == null ? null : GreekTime.toMillis(time);
    }

    @TypeConverter
    public static LocalDateTime fromMillis(Long millis) {
        return millis == null ? null : GreekTime.fromMillis(millis);
    }

    // ----- Κατάλογος: ολόκληρο έγγραφο JSON σε μία στήλη -----

    // Δεν χρειάζονται δικοί τους πίνακες. Ο κατάλογος διαβάζεται πάντα ολόκληρος και η αναζήτηση
    // μέσα του γίνεται σε Java, όχι με SQL.

    @TypeConverter
    public static String toJson(Branch branch) {
        try {
            return branch == null ? null : CatalogJson.writeBranch(branch).toString();
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Επιστρέφει null και όταν το αντίγραφο το έγραψε παλιότερη έκδοση της εφαρμογής, με άλλα
     * πεδία. Το κατάστημα λείπει μόνο μέχρι τον επόμενο συγχρονισμό, που θα το γράψει ξανά.
     */
    @TypeConverter
    public static Branch toBranch(String json) {
        try {
            return json == null ? null : CatalogJson.readBranch(new JSONObject(json));
        } catch (JSONException e) {
            return null;
        }
    }

    @TypeConverter
    public static String toJson(Service service) {
        try {
            return CatalogJson.writeService(service).toString();
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    @TypeConverter
    public static Service toService(String json) {
        try {
            return CatalogJson.readService(new JSONObject(json));
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    // ----- Σύνολα -----

    /** Μικρό σύνολο κωδικών ως κείμενο, π.χ. «1,2,6». */
    @TypeConverter
    public static String toText(Set<Integer> ids) {
        List<String> texts = new ArrayList<>();
        for (int id : ids) {
            texts.add(String.valueOf(id));
        }
        return String.join(",", texts);
    }

    @TypeConverter
    public static Set<Integer> toIds(String text) {
        Set<Integer> ids = new TreeSet<>();
        for (String id : text.split(",")) {
            if (!id.isEmpty()) {
                ids.add(Integer.parseInt(id));
            }
        }
        return ids;
    }
}
